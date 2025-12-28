package com.example.paidal_stepcounterapp.RoomDB.Dao

import androidx.room.*
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StepDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStep(step: StepEntity)

    @Update
    suspend fun updateStep(step: StepEntity)

    @Delete
    suspend fun deleteStep(step: StepEntity)

    @Query("SELECT * FROM steps_table WHERE date = :date")
    suspend fun getStepByDate(date: String): StepEntity?

    @Query("SELECT * FROM steps_table WHERE date = :date")
    fun getStepByDateFlow(date: String): Flow<StepEntity?>

    @Query("SELECT * FROM steps_table ORDER BY date DESC")
    fun getAllSteps(): Flow<List<StepEntity>>

    @Query("SELECT * FROM steps_table ORDER BY date DESC LIMIT 7")
    suspend fun getLastSevenDays(): List<StepEntity>

    @Query("SELECT * FROM steps_table ORDER BY date DESC LIMIT 30")
    suspend fun getLastThirtyDays(): List<StepEntity>

    @Query("SELECT * FROM steps_table WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    suspend fun getStepsBetweenDates(startDate: String, endDate: String): List<StepEntity>

    @Query("SELECT SUM(steps) FROM steps_table")
    suspend fun getTotalSteps(): Int?

    @Query("SELECT SUM(distance) FROM steps_table")
    suspend fun getTotalDistance(): Double?

    @Query("SELECT SUM(calories) FROM steps_table")
    suspend fun getTotalCalories(): Int?

    @Query("SELECT SUM(co2Saved) FROM steps_table")
    suspend fun getTotalCO2Saved(): Double?

    @Query("SELECT COUNT(*) FROM steps_table WHERE goalMet = 1")
    suspend fun getGoalMetDaysCount(): Int

    @Query("DELETE FROM steps_table WHERE date < :date")
    suspend fun deleteOldRecords(date: String)

    @Query("SELECT * FROM steps_table ORDER BY date DESC")
    suspend fun getAllStepsForStreak(): List<StepEntity>

    @Query("SELECT * FROM steps_table WHERE date = :date LIMIT 1")
    fun getStepByDateSync(date: String): StepEntity?

    @Query("SELECT steps FROM steps_table WHERE date = :date LIMIT 1")
    fun getStepCountByDateSync(date: String): Int
}