package com.example.paidal_stepcounterapp.viewModel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.paidal_stepcounterapp.RoomDB.repository.AchievementRepository
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository
import com.example.paidal_stepcounterapp.StepCalculator
import com.example.paidal_stepcounterapp.DateUtils
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StepViewModel(
    private val stepRepository: StepRepository,
    private val achievementRepository: AchievementRepository,
    application: Application
) : AndroidViewModel(application) {

    private val context: Context get() = getApplication<Application>().applicationContext
    private val prefs = context.getSharedPreferences("step_prefs", Context.MODE_PRIVATE)

    // PRIMARY SOURCE: Read from SharedPreferences (same as StepCounterService)
    private val todayStepsFlow = object : Flow<Int> {
        override suspend fun collect(collector: FlowCollector<Int>) {
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == "daily_steps" || key == "last_date") {
                    viewModelScope.launch {
                        collector.emit(getTodayStepsFromPrefs())
                    }
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)

            // Initial value
            collector.emit(getTodayStepsFromPrefs())

            // Keep listening until ViewModel is cleared
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                prefs.unregisterOnSharedPreferenceChangeListener(listener)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = getTodayStepsFromPrefs()
    )

    private fun getTodayStepsFromPrefs(): Int {
        val today = DateUtils.getCurrentDate()
        val savedDate = prefs.getString("last_date", "") ?: ""
        return if (savedDate == today) {
            prefs.getInt("daily_steps", 0)
        } else {
            0
        }
    }

    // Public flows
    val todaySteps: StateFlow<Int> = todayStepsFlow

    val distance = todaySteps.map { StepCalculator.calculateDistance(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val calories = todaySteps.map { StepCalculator.calculateCalories(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val co2Saved = todaySteps.map { StepCalculator.calculateCO2Saved(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val _currentStreak = MutableStateFlow(0)
    val currentStreak: StateFlow<Int> = _currentStreak

    private val _weeklyData = MutableStateFlow<List<StepEntity>>(emptyList())
    val weeklyData: StateFlow<List<StepEntity>> = _weeklyData

    val achievements = achievementRepository.getAllAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _greenPoints = MutableStateFlow(0)
    val greenPoints: StateFlow<Int> = _greenPoints

    private val _totalTreesPlanted = MutableStateFlow(0)
    val totalTreesPlanted: StateFlow<Int> = _totalTreesPlanted

    init {
        initializeData()
        observeStepChangesForAchievements()
    }

    private fun initializeData() {
        viewModelScope.launch {
            achievementRepository.initializeAchievements()
            loadWeeklyData()
            calculateStreak()
            calculateTotalStats()
        }
    }

    private fun observeStepChangesForAchievements() {
        viewModelScope.launch {
            todaySteps.collect { steps ->
                // Save to DB every 100 steps (same as service)
                if (steps > 0 && steps % 20 == 0) {
                    stepRepository.updateTodaySteps(steps)
                }
                checkAchievements(steps)
            }
        }
    }

    private fun loadWeeklyData() {
        viewModelScope.launch {
            _weeklyData.value = stepRepository.getLastSevenDays()
        }
    }

    private fun calculateStreak() {
        viewModelScope.launch {
            val streak = stepRepository.calculateCurrentStreak()
            _currentStreak.value = streak
        }
    }

    private fun calculateTotalStats() {
        viewModelScope.launch {
            val totalSteps = stepRepository.getTotalLifetimeSteps() // Make sure this method exists
            _totalTreesPlanted.value = StepCalculator.calculateTreesEarned(totalSteps)

            val unlockedCount = achievementRepository.getUnlockedCount()
            _greenPoints.value = StepCalculator.calculateGreenPoints(
                totalSteps = totalSteps,
                streak = _currentStreak.value,
                achievementsUnlocked = unlockedCount
            )
        }
    }

    private fun checkAchievements(steps: Int) {
        viewModelScope.launch {
            val streak = _currentStreak.value
            val totalCO2 = stepRepository.getTotalCO2Saved() ?: 0.0

            // Daily goal progress
            val dailyProgress = ((steps.coerceAtMost(10000) / 10000f) * 100).toInt()
            achievementRepository.updateProgress(1, dailyProgress)
            if (steps >= 10000) achievementRepository.unlockAchievement(1)

            // Streak progress
            val p3 = ((streak.coerceAtMost(3) / 3f) * 100).toInt()
            achievementRepository.updateProgress(2, p3)
            if (streak >= 3) achievementRepository.unlockAchievement(2)

            val p7 = ((streak.coerceAtMost(7) / 7f) * 100).toInt()
            achievementRepository.updateProgress(3, p7)
            if (streak >= 7 && streak<15) achievementRepository.unlockAchievement(3)

            val p15 = ((streak.coerceAtMost(15) / 15f) * 100).toInt()
            achievementRepository.updateProgress(4, p15)
            if (streak >= 15 && streak<30) achievementRepository.unlockAchievement(3)

            // Add others...
            calculateTotalStats()
        }
    }

    // Optional: Force refresh (e.g., when app resumes)
//    fun refreshTodaySteps() {
//        viewModelScope.launch {
//            todayStepsFlow.value = getTodayStepsFromPrefs()
//        }
//    }

    override fun onCleared() {
        super.onCleared()
        // No need to unregister sensor — we don't have one!
        // Final save is handled by StepCounterService
    }
}