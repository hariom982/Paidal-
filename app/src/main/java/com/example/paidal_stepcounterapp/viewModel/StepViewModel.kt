package com.example.paidal_stepcounterapp.viewModel

import android.app.Application
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import com.example.paidal_stepcounterapp.RoomDB.repository.AchievementRepository
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository
import com.example.paidal_stepcounterapp.StepCalculator
import com.example.paidal_stepcounterapp.StepSensorManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
class StepViewModel(
    private val stepRepository: StepRepository,
    private val achievementRepository: AchievementRepository,
    application: Application
) : AndroidViewModel(application) {

    private val stepSensorManager = StepSensorManager(application)

    // Real-time sensor steps
    val sensorSteps = stepSensorManager.stepCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    // Today's data from sensor
    val todaySteps = sensorSteps
    val distance = todaySteps.map { StepCalculator.calculateDistance(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    val calories = todaySteps.map { StepCalculator.calculateCalories(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val co2Saved = todaySteps.map { StepCalculator.calculateCO2Saved(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Streak from database
    private val _currentStreak = MutableStateFlow(0)
    val currentStreak: StateFlow<Int> = _currentStreak

    // Weekly data from database
    private val _weeklyData = MutableStateFlow<List<StepEntity>>(emptyList())
    val weeklyData: StateFlow<List<StepEntity>> = _weeklyData

    // Achievements from database
    val achievements = achievementRepository.getAllAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Total stats from database
    private val _greenPoints = MutableStateFlow(0)
    val greenPoints: StateFlow<Int> = _greenPoints

    private val _totalTreesPlanted = MutableStateFlow(0)
    val totalTreesPlanted: StateFlow<Int> = _totalTreesPlanted

    init {
        initializeData()
        observeSensorSteps()
    }

    private fun initializeData() {
        viewModelScope.launch {
            // Initialize achievements if first launch
            achievementRepository.initializeAchievements()

            // Load historical data
            loadWeeklyData()
            calculateStreak()
            calculateTotalStats()
        }
    }

    fun startStepTracking() {
        stepSensorManager.startListening()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun observeSensorSteps() {
        viewModelScope.launch {
            sensorSteps.collect { steps ->
                // Save to database every 100 steps
                if (steps > 0 && steps % 100 == 0) {
                    stepRepository.updateTodaySteps(steps)
                    checkAchievements(steps)
                }
            }
        }
    }

    private fun loadWeeklyData() {
        viewModelScope.launch {
            val weekly = stepRepository.getLastSevenDays()
            _weeklyData.value = weekly
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun calculateStreak() {
        viewModelScope.launch {
            val streak = stepRepository.calculateCurrentStreak()
            _currentStreak.value = streak
        }
    }

    private fun calculateTotalStats() {
        viewModelScope.launch {
            val totalSteps = stepRepository.getTotalLifetimeSteps()
            _totalTreesPlanted.value = StepCalculator.calculateTreesEarned(totalSteps)

            val unlockedCount = achievementRepository.getUnlockedCount()
            _greenPoints.value = StepCalculator.calculateGreenPoints(
                totalSteps = totalSteps,
                streak = _currentStreak.value,
                achievementsUnlocked = unlockedCount
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun checkAchievements(steps: Int) {
        viewModelScope.launch {
            val streak = _currentStreak.value

            // Daily achievements
            if (steps >= 10000) {
                achievementRepository.unlockAchievement(1)
            }

            // Streak-based
            when (streak) {
                3 -> achievementRepository.unlockAchievement(2)
                7 -> achievementRepository.unlockAchievement(3)
                15 -> achievementRepository.unlockAchievement(4)
                30 -> achievementRepository.unlockAchievement(5)
            }

            // CO2-based
            val totalCO2 = stepRepository.getTotalCO2Saved()
            when {
                totalCO2 >= 50.0 -> achievementRepository.unlockAchievement(11)
                totalCO2 >= 10.0 -> achievementRepository.unlockAchievement(10)
                totalCO2 >= 1.0 -> achievementRepository.unlockAchievement(9)
            }

            // Trees-based
            if (_totalTreesPlanted.value >= 50) {
                achievementRepository.unlockAchievement(7)
            }

            // Recalculate stats after unlock
            calculateTotalStats()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stepSensorManager.stopListening()
    }
}