package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

const val SLOT_MAIN = "main"
const val SLOT_CHECKPOINT = "checkpoint"

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotId: String,
    val schemaVersion: Int,
    val missionIndex: Int,
    val areaName: String,
    val elapsedSeconds: Float,
    val updatedAtEpochMs: Long,
    val payload: String,
)

@Entity(tableName = "unlocked_endings")
data class UnlockedEndingEntity(
    @PrimaryKey val endingId: String,
    val unlockedAtEpochMs: Long,
    val bestTimeSeconds: Float,
)

data class SaveSlotSummary(
    val slotId: String,
    val missionIndex: Int,
    val areaName: String,
    val elapsedSeconds: Float,
    val updatedAtEpochMs: Long,
)

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM save_slots ORDER BY updatedAtEpochMs DESC")
    fun observeAllSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlot(slotId: String): SaveSlotEntity?

    @Query("SELECT * FROM save_slots ORDER BY updatedAtEpochMs DESC LIMIT 1")
    suspend fun getLatestSlot(): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots")
    suspend fun clearAllSlots()

    @Query("SELECT * FROM unlocked_endings")
    fun observeEndings(): Flow<List<UnlockedEndingEntity>>

    @Query("SELECT * FROM unlocked_endings WHERE endingId = :endingId LIMIT 1")
    suspend fun getEnding(endingId: String): UnlockedEndingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnding(ending: UnlockedEndingEntity)
}

@Database(
    entities = [SaveSlotEntity::class, UnlockedEndingEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HorrorDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao

    companion object {
        @Volatile
        private var instance: HorrorDatabase? = null

        fun getInstance(context: Context): HorrorDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HorrorDatabase::class.java,
                    "horror_escape_3d.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}

class SaveRepository(private val dao: SaveSlotDao) {

    val summariesFlow: Flow<List<SaveSlotSummary>> = dao.observeAllSlots().map { list ->
        list.map {
            SaveSlotSummary(
                slotId = it.slotId,
                missionIndex = it.missionIndex,
                areaName = it.areaName,
                elapsedSeconds = it.elapsedSeconds,
                updatedAtEpochMs = it.updatedAtEpochMs,
            )
        }
    }

    val unlockedEndingsFlow: Flow<Set<EndingType>> = dao.observeEndings().map { list ->
        list.map { EndingType.fromId(it.endingId) }.toSet()
    }

    suspend fun save(slotId: String, data: GameSaveData) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val stamped = data.copy(version = SAVE_SCHEMA_VERSION, savedAtEpochMs = now)
        val payload = GameSaveSerializer.encode(stamped)
        dao.upsertSlot(
            SaveSlotEntity(
                slotId = slotId,
                schemaVersion = SAVE_SCHEMA_VERSION,
                missionIndex = stamped.missionIndex,
                areaName = stamped.areaName,
                elapsedSeconds = stamped.elapsedSeconds,
                updatedAtEpochMs = now,
                payload = payload,
            ),
        )
    }

    suspend fun load(slotId: String): GameSaveData? = withContext(Dispatchers.IO) {
        val entity = dao.getSlot(slotId) ?: return@withContext null
        GameSaveSerializer.decode(entity.payload)
    }

    suspend fun loadLatest(): GameSaveData? = withContext(Dispatchers.IO) {
        val entity = dao.getLatestSlot() ?: return@withContext null
        GameSaveSerializer.decode(entity.payload)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAllSlots()
    }

    suspend fun recordEnding(ending: EndingType, elapsedSeconds: Float) = withContext(Dispatchers.IO) {
        val existing = dao.getEnding(ending.id)
        val best = if (existing != null) minOf(existing.bestTimeSeconds, elapsedSeconds) else elapsedSeconds
        dao.upsertEnding(
            UnlockedEndingEntity(
                endingId = ending.id,
                unlockedAtEpochMs = System.currentTimeMillis(),
                bestTimeSeconds = best,
            ),
        )
    }
}
