package com.example.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "learned_items")
data class LearnedItemEntity(
    @PrimaryKey val id: String,
    val category: String, // "number", "word", "color", "shape", "animal", "game"
    val label: String,
    val masteryCount: Int = 1,
    val lastPracticedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val secondsUsed: Int = 0,
    val starsEarned: Int = 0,
    val gamesCompleted: Int = 0
)

@Dao
interface MinikDao {
    @Query("SELECT * FROM learned_items ORDER BY lastPracticedAt DESC")
    fun observeLearnedItems(): Flow<List<LearnedItemEntity>>

    @Query("SELECT * FROM learned_items WHERE id = :id LIMIT 1")
    suspend fun getLearnedItem(id: String): LearnedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLearnedItem(item: LearnedItemEntity)

    @Query("SELECT * FROM daily_activity WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyActivity(dateKey: String): Flow<DailyActivityEntity?>

    @Query("SELECT * FROM daily_activity WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyActivity(dateKey: String): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    @Query("DELETE FROM learned_items")
    suspend fun clearLearnedItems()

    @Query("DELETE FROM daily_activity")
    suspend fun clearDailyActivity()
}

@Database(
    entities = [LearnedItemEntity::class, DailyActivityEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MinikDatabase : RoomDatabase() {
    abstract fun minikDao(): MinikDao

    companion object {
        @Volatile
        private var INSTANCE: MinikDatabase? = null

        fun getInstance(context: Context): MinikDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MinikDatabase::class.java,
                    "minik_zeka_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
