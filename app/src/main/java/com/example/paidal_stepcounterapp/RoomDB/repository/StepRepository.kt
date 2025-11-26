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

    @RequiresApi(Build.VERSION_CODES.O)
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    // Get today's steps
    @RequiresApi(Build.VERSION_CODES.O)
    fun getTodayStepsFlow(): Flow<StepEntity?> {
        val today = LocalDate.now().format(dateFormatter)
        return stepDao.getStepByDateFlow(today)
    }

    // Get all steps
    fun getAllSteps(): Flow<List<StepEntity>> {
        return stepDao.getAllSteps()
    }

    // Insert or update today's steps
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun updateTodaySteps(steps: Int) {
        val today = LocalDate.now().format(dateFormatter)
        val existing = stepDao.getStepByDate(today)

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

    // Get last 7 days
    suspend fun getLastSevenDays(): List<StepEntity> {
        return stepDao.getLastSevenDays()
    }

    // Get last 30 days
    suspend fun getLastThirtyDays(): List<StepEntity> {
        return stepDao.getLastThirtyDays()
    }

    // Calculate current streak
    @RequiresApi(Build.VERSION_CODES.O)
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

    // Get total lifetime steps
    suspend fun getTotalLifetimeSteps(): Int {
        return stepDao.getTotalSteps() ?: 0
    }

    // Get total distance
    suspend fun getTotalDistance(): Double {
        return stepDao.getTotalDistance() ?: 0.0
    }

    // Get total calories
    suspend fun getTotalCalories(): Int {
        return stepDao.getTotalCalories() ?: 0
    }

    // Get total CO2 saved
    suspend fun getTotalCO2Saved(): Double {
        return stepDao.getTotalCO2Saved() ?: 0.0
    }

    // Get goal met days
    suspend fun getGoalMetDays(): Int {
        return stepDao.getGoalMetDaysCount()
    }

    // Delete records older than 90 days
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun deleteOldRecords() {
        val ninetyDaysAgo = LocalDate.now().minusDays(90).format(dateFormatter)
        stepDao.deleteOldRecords(ninetyDaysAgo)
    }
}