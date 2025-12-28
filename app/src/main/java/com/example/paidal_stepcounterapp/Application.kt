package com.example.paidal_stepcounterapp

import android.app.Application
import android.content.Intent
import android.os.Build
import com.example.paidal_stepcounterapp.RoomDB.Dao.StepDao
import com.example.paidal_stepcounterapp.RoomDB.database.AppDatabase
import com.example.paidal_stepcounterapp.RoomDB.repository.AchievementRepository
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository
import com.example.paidal_stepcounterapp.dataModels.Achievement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PaidalApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database by lazy {
        AppDatabase.getDatabase(this)
    }

    val stepRepository by lazy {
        StepRepository(database.stepDao())
    }

    val achievementRepository by lazy {
        AchievementRepository(database.achievementDao())
    }

    override fun onCreate() {
        super.onCreate()

        // Initialize achievements
        applicationScope.launch {
            try {
                achievementRepository.initializeAchievements()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Schedule daily reset at midnight
        DailyResetWorker.scheduleDailyReset(this)

        // Start foreground service for continuous tracking
        startStepCounterService()
    }

    private fun startStepCounterService() {
        val serviceIntent = Intent(this, StepCounterService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }
}