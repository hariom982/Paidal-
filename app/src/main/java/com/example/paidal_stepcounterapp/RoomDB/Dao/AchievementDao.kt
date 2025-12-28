package com.example.paidal_stepcounterapp.RoomDB.Dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.paidal_stepcounterapp.RoomDB.AchievementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: AchievementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAchievements(achievements: List<AchievementEntity>)

    @Update
    suspend fun updateAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM achievements_table")
    fun getAllAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements_table")
    suspend fun getAllAchievementsSync(): List<AchievementEntity>

    @Query("SELECT * FROM achievements_table WHERE id = :id")
    suspend fun getAchievementById(id: Int): AchievementEntity?

    @Query("SELECT * FROM achievements_table WHERE unlocked = 1")
    suspend fun getUnlockedAchievements(): List<AchievementEntity>

    @Query("SELECT * FROM achievements_table WHERE unlocked = 0")
    suspend fun getLockedAchievements(): List<AchievementEntity>

    @Query("SELECT * FROM achievements_table WHERE category = :category")
    suspend fun getAchievementsByCategory(category: String): List<AchievementEntity>

    @Query("SELECT COUNT(*) FROM achievements_table WHERE unlocked = 1")
    suspend fun getUnlockedCount(): Int

    @Query("UPDATE achievements_table SET unlocked = 1, unlockedDate = :date WHERE id = :id")
    suspend fun unlockAchievement(id: Int, date: String)

    @Query("UPDATE achievements_table SET progress = :progress WHERE id = :id")
    suspend fun updateProgress(id: Int, progress: Int)
}