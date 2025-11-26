package com.example.paidal_stepcounterapp.RoomDB.Dao

import androidx.room.*
import com.example.paidal_stepcounterapp.RoomDB.UserStatsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserStatsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStats(stats: UserStatsEntity)

    @Update
    suspend fun updateStats(stats: UserStatsEntity)

    @Query("SELECT * FROM user_stats_table WHERE id = 1")
    fun getUserStats(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats_table WHERE id = 1")
    suspend fun getUserStatsOnce(): UserStatsEntity?

    @Query("UPDATE user_stats_table SET totalSteps = :steps WHERE id = 1")
    suspend fun updateTotalSteps(steps: Int)

    @Query("UPDATE user_stats_table SET greenPoints = :points WHERE id = 1")
    suspend fun updateGreenPoints(points: Int)

    @Query("UPDATE user_stats_table SET currentStreak = :streak WHERE id = 1")
    suspend fun updateCurrentStreak(streak: Int)

    @Query("UPDATE user_stats_table SET longestStreak = :streak WHERE id = 1")
    suspend fun updateLongestStreak(streak: Int)
}