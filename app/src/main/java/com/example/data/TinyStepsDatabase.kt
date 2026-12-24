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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "win_records")
data class WinRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskTitle: String,
    val completedSteps: Int,
    val totalSteps: Int,
    val focusedSeconds: Int,
    val energyLevelName: String,
    val sourceLabel: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val moodTag: String = ""
)

@Entity(tableName = "cached_breakdowns")
data class CachedBreakdownEntity(
    @PrimaryKey val cacheKey: String,
    val taskTitle: String,
    val encouragement: String,
    val stepsJson: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_chore_packs")
data class CustomChorePackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedTitle: String,
    val title: String,
    val encouragement: String,
    val stepsJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "parked_thoughts")
data class ParkedThoughtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface TinyStepsDao {
    @Query("SELECT * FROM win_records ORDER BY timestampMillis DESC")
    fun observeAllWins(): Flow<List<WinRecordEntity>>

    @Query("SELECT * FROM win_records ORDER BY timestampMillis DESC")
    suspend fun getAllWinsOnce(): List<WinRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWin(record: WinRecordEntity): Long

    @Query("UPDATE win_records SET moodTag = :moodTag WHERE id = :id")
    suspend fun updateWinMood(id: Long, moodTag: String)

    @Query("DELETE FROM win_records WHERE id = :id")
    suspend fun deleteWin(id: Long)

    @Query("SELECT * FROM cached_breakdowns WHERE cacheKey = :key LIMIT 1")
    suspend fun findCachedBreakdown(key: String): CachedBreakdownEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCachedBreakdown(entity: CachedBreakdownEntity)

    @Query("DELETE FROM cached_breakdowns")
    suspend fun clearCache()

    @Query("SELECT * FROM custom_chore_packs ORDER BY createdAtMillis DESC")
    fun observeCustomPacks(): Flow<List<CustomChorePackEntity>>

    @Query("SELECT * FROM custom_chore_packs ORDER BY createdAtMillis DESC")
    suspend fun getAllCustomPacksOnce(): List<CustomChorePackEntity>

    @Query("SELECT * FROM custom_chore_packs WHERE normalizedTitle = :normalizedTitle LIMIT 1")
    suspend fun findCustomPackByNormalizedTitle(normalizedTitle: String): CustomChorePackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomPack(entity: CustomChorePackEntity): Long

    @Query("DELETE FROM custom_chore_packs WHERE id = :id")
    suspend fun deleteCustomPack(id: Long)

    @Query("SELECT * FROM parked_thoughts ORDER BY createdAtMillis DESC")
    fun observeParkedThoughts(): Flow<List<ParkedThoughtEntity>>

    @Query("SELECT * FROM parked_thoughts ORDER BY createdAtMillis DESC")
    suspend fun getAllParkedThoughtsOnce(): List<ParkedThoughtEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParkedThought(entity: ParkedThoughtEntity): Long

    @Query("DELETE FROM parked_thoughts WHERE id = :id")
    suspend fun deleteParkedThought(id: Long)
}

@Database(
    entities = [
        WinRecordEntity::class,
        CachedBreakdownEntity::class,
        CustomChorePackEntity::class,
        ParkedThoughtEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class TinyStepsDatabase : RoomDatabase() {
    abstract fun dao(): TinyStepsDao

    companion object {
        @Volatile
        private var INSTANCE: TinyStepsDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_chore_packs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `normalizedTitle` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `encouragement` TEXT NOT NULL,
                        `stepsJson` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `parked_thoughts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `text` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `win_records` ADD COLUMN `moodTag` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): TinyStepsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TinyStepsDatabase::class.java,
                    "tinysteps_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
