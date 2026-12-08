package com.example.game.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
  @PrimaryKey val slotId: Int, // 0 = Auto-Save, 1..3 = Manual Slots
  val slotName: String,
  val playerLevel: Int,
  val biomeName: String,
  val dayCount: Int,
  val playTimeSeconds: Long,
  val updatedAtMillis: Long,
  val payloadJson: String,
)

@Dao
interface SaveSlotDao {
  @Query("SELECT * FROM save_slots ORDER BY updatedAtMillis DESC")
  fun observeAllSlots(): Flow<List<SaveSlotEntity>>

  @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
  suspend fun getSlot(slotId: Int): SaveSlotEntity?

  @Query("SELECT * FROM save_slots ORDER BY updatedAtMillis DESC LIMIT 1")
  suspend fun getLatestSlot(): SaveSlotEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSlot(slot: SaveSlotEntity)

  @Query("DELETE FROM save_slots WHERE slotId = :slotId")
  suspend fun deleteSlot(slotId: Int)
}

@Database(entities = [SaveSlotEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
  abstract fun saveSlotDao(): SaveSlotDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "drx_echoes_db",
        ).build().also { instance = it }
      }
  }
}

class SaveRepository(private val dao: SaveSlotDao) {
  val slots: Flow<List<SaveSlotEntity>> = dao.observeAllSlots()

  suspend fun getSlot(slotId: Int): SaveSlotEntity? = dao.getSlot(slotId)

  suspend fun getLatestSlot(): SaveSlotEntity? = dao.getLatestSlot()

  suspend fun saveSlot(slot: SaveSlotEntity) = dao.upsertSlot(slot)

  suspend fun deleteSlot(slotId: Int) = dao.deleteSlot(slotId)
}
