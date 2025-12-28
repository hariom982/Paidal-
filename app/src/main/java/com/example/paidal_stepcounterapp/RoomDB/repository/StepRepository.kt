package com.example.paidal_stepcounterapp.RoomDB.repository

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.paidal_stepcounterapp.RoomDB.Dao.StepDao
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import com.example.paidal_stepcounterapp.StepCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class StepRepository(private val stepDao: StepDao) {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    // ==================== ASYNCHRONOUS / FLOW ====================

    fun getTodayStepsFlow(): Flow<StepEntity?> {
        val today = LocalDate.now().format(dateFormatter)
        return stepDao.getStepByDateFlow(today)
    }

    suspend fun getLastSevenDays(): List<StepEntity> = stepDao.getLastSevenDays()

    // ==================== SYNCHRONOUS (FOR REBOOT RECOVERY) ====================

    /**
     * Synchronous version to get today's StepEntity.
     * Used in StepCounterService when recovering steps after device reboot.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun getTodayStepsSync(): StepEntity? {
        val today = LocalDate.now().format(dateFormatter)
        return stepDao.getStepByDateSync(today)  // You'll need this in StepDao
    }

    /**
     * Synchronous version to get just today's step count (int).
     * More lightweight than fetching full entity.
     */
    @JvmName("getTodayStepCountSync")
    fun getTodayStepCountSync(): Int {
        val today = LocalDate.now().format(dateFormatter)
        return stepDao.getStepCountByDateSync(today)
    }

    // ==================== CORE OPERATIONS ====================

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun updateTodaySteps(steps: Int) {
        val today = LocalDate.now().format(dateFormatter)
        val existing = stepDao.getStepByDate(today)  // existing suspend is fine here

        val distance = StepCalculator.calculateDistance(steps)
        val calories = StepCalculator.calculateCalories(steps)
        val co2Saved = StepCalculator.calculateCO2Saved(steps)
        val goalMet = steps >= 10000

        val stepEntity = StepEntity(
            date = today,
            steps = steps,
            distance = distance,
            calories = calories,
            co2Saved = co2Saved,
            goalMet = goalMet
        )

        if (existing != null) {
            stepDao.updateStep(stepEntity)
        } else {
            stepDao.insertStep(stepEntity)
        }
    }

    // ==================== STATISTICS ====================

    suspend fun calculateCurrentStreak(): Int {
        val allSteps = stepDao.getAllStepsForStreak()
        var streak = 0
        var currentDate = LocalDate.now()

        for (i in 0 until allSteps.size) {
            val dateStr = currentDate.format(dateFormatter)
            val record = allSteps.find { it.date == dateStr }

            if (record != null && record.goalMet) {
                streak++
                currentDate = currentDate.minusDays(1)
            } else {
                break
            }
        }

        return streak
    }

    suspend fun getTotalLifetimeSteps(): Int = stepDao.getTotalSteps() ?: 0
    suspend fun getTotalDistance(): Double = stepDao.getTotalDistance() ?: 0.0
    suspend fun getTotalCalories(): Int = stepDao.getTotalCalories() ?: 0
    suspend fun getTotalCO2Saved(): Double = stepDao.getTotalCO2Saved() ?: 0.0
    suspend fun getGoalMetDays(): Int = stepDao.getGoalMetDaysCount()

    // ==================== MAINTENANCE ====================

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun deleteOldRecords() {
        val ninetyDaysAgo = LocalDate.now().minusDays(90).format(dateFormatter)
        stepDao.deleteOldRecords(ninetyDaysAgo)
    }
}