package com.example.paidal_stepcounterapp

import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.roundToInt

object StepCalculator {

    // Constants - Can be customized per user profile
    private const val STEPS_PER_KM = 1250.0 // Average for adults (varies by height)
    private const val CALORIES_PER_STEP = 0.04 // Approximate (varies by weight)
    private const val CO2_SAVED_PER_KM = 0.12 // kg CO2 saved vs driving a car
    private const val TREE_PLANTING_RATIO = 10000 // 10,000 steps = 1 tree planted

    /**
     * Calculate distance walked in kilometers
     * @param steps Total steps walked
     * @return Distance in kilometers
     */
    fun calculateDistance(steps: Int): Double {
        return (steps.toDouble() / STEPS_PER_KM).roundTo(2)
    }

    /**
     * Calculate distance walked in miles
     * @param steps Total steps walked
     * @return Distance in miles
     */
    fun calculateDistanceMiles(steps: Int): Double {
        return (calculateDistance(steps) * 0.621371).roundTo(2)
    }

    /**
     * Calculate calories burned
     * @param steps Total steps walked
     * @return Calories burned (kcal)
     */
    fun calculateCalories(steps: Int): Int {
        return (steps * CALORIES_PER_STEP).roundToInt()
    }

    /**
     * Calculate calories burned with weight factor
     * @param steps Total steps walked
     * @param weightKg User's weight in kilograms
     * @return Calories burned (kcal)
     */
    fun calculateCaloriesWithWeight(steps: Int, weightKg: Double): Int {
        // More accurate formula: 0.04 * weight(kg) * steps / 100
        return ((0.04 * weightKg * steps) / 100).roundToInt()
    }

    /**
     * Calculate CO2 saved (assuming walking instead of driving)
     * @param steps Total steps walked
     * @return CO2 saved in kilograms
     */
    fun calculateCO2Saved(steps: Int): Double {
        val distanceKm = calculateDistance(steps)
        return (distanceKm * CO2_SAVED_PER_KM).roundTo(2)
    }

    /**
     * Calculate trees earned based on steps
     * @param steps Total steps walked
     * @return Number of trees to be planted
     */
    fun calculateTreesEarned(steps: Int): Int {
        return steps / TREE_PLANTING_RATIO
    }

    /**
     * Calculate progress towards next tree (percentage)
     * @param steps Total steps walked
     * @return Progress percentage (0-100)
     */
    fun calculateTreeProgress(steps: Int): Int {
        val remainder = steps % TREE_PLANTING_RATIO
        return ((remainder.toDouble() / TREE_PLANTING_RATIO) * 100).toInt()
    }

    /**
     * Calculate steps remaining to earn next tree
     * @param steps Total steps walked
     * @return Steps remaining
     */
    fun calculateStepsToNextTree(steps: Int): Int {
        val remainder = steps % TREE_PLANTING_RATIO
        return TREE_PLANTING_RATIO - remainder
    }

    /**
     * Calculate current streak from step records
     * @param stepRecords List of (date, steps) pairs, sorted by date descending
     * @return Number of consecutive days with goal met
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun calculateStreak(stepRecords: List<Pair<String, Int>>, dailyGoal: Int = 10000): Int {
        if (stepRecords.isEmpty()) return 0

        // Sort by date descending (most recent first)
        val sorted = stepRecords.sortedByDescending { it.first }

        var streak = 0
        var previousDate: String? = null

        for ((date, steps) in sorted) {
            // Check if goal was met
            if (steps >= dailyGoal) {
                // For first day or consecutive day
                if (previousDate == null || isConsecutiveDay(previousDate, date)) {
                    streak++
                    previousDate = date
                } else {
                    // Streak broken
                    break
                }
            } else {
                // Goal not met, streak broken
                break
            }
        }

        return streak
    }

    /**
     * Check if two dates are consecutive
     * @param newerDate The more recent date (e.g., "2024-11-23")
     * @param olderDate The older date (e.g., "2024-11-22")
     * @return True if dates are consecutive
     */
    @RequiresApi(Build.VERSION_CODES.O)
    private fun isConsecutiveDay(newerDate: String, olderDate: String): Boolean {
        return try {
            val newer = java.time.LocalDate.parse(newerDate)
            val older = java.time.LocalDate.parse(olderDate)
            java.time.temporal.ChronoUnit.DAYS.between(older, newer) == 1L
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Calculate green points based on achievements
     * @param totalSteps Total lifetime steps
     * @param streak Current streak
     * @param achievementsUnlocked Number of achievements unlocked
     * @return Total green points
     */
    fun calculateGreenPoints(
        totalSteps: Int,
        streak: Int,
        achievementsUnlocked: Int
    ): Int {
        val stepPoints = totalSteps / 1000 // 1 point per 1,000 steps
        val streakBonus = streak * 5 // 5 points per streak day
        val achievementBonus = achievementsUnlocked * 10 // 10 points per achievement

        return stepPoints + streakBonus + achievementBonus
    }

    /**
     * Calculate weekly average steps
     * @param weeklySteps List of daily step counts
     * @return Average steps per day
     */
    fun calculateWeeklyAverage(weeklySteps: List<Int>): Int {
        if (weeklySteps.isEmpty()) return 0
        return weeklySteps.sum() / weeklySteps.size
    }

    /**
     * Calculate monthly total steps
     * @param monthlySteps List of daily step counts
     * @return Total steps in month
     */
    fun calculateMonthlyTotal(monthlySteps: List<Int>): Int {
        return monthlySteps.sum()
    }

    /**
     * Calculate percentage of goal achieved
     * @param steps Current steps
     * @param goal Daily goal
     * @return Percentage (0-100+)
     */
    fun calculateGoalPercentage(steps: Int, goal: Int = 10000): Int {
        return ((steps.toDouble() / goal) * 100).toInt()
    }

    /**
     * Estimate time walked (in minutes)
     * Assumption: Average walking speed is 100 steps/minute
     * @param steps Total steps
     * @return Time in minutes
     */
    fun calculateTimeWalked(steps: Int): Int {
        return steps / 100 // ~100 steps per minute
    }

    /**
     * Calculate pace (minutes per kilometer)
     * @param steps Total steps
     * @param timeMinutes Time walked in minutes
     * @return Pace in minutes per km
     */
    fun calculatePace(steps: Int, timeMinutes: Int): Double {
        val distanceKm = calculateDistance(steps)
        return if (distanceKm > 0) {
            (timeMinutes.toDouble() / distanceKm).roundTo(2)
        } else {
            0.0
        }
    }

    /**
     * Calculate speed (km per hour)
     * @param steps Total steps
     * @param timeMinutes Time walked in minutes
     * @return Speed in km/h
     */
    fun calculateSpeed(steps: Int, timeMinutes: Int): Double {
        val distanceKm = calculateDistance(steps)
        return if (timeMinutes > 0) {
            ((distanceKm / timeMinutes) * 60).roundTo(2)
        } else {
            0.0
        }
    }

    /**
     * Get motivational message based on progress
     * @param steps Current steps
     * @param goal Daily goal
     * @return Motivational message
     */
    fun getMotivationalMessage(steps: Int, goal: Int = 10000): String {
        val percentage = calculateGoalPercentage(steps, goal)
        return when {
            percentage >= 100 -> "🎉 Goal achieved! You're amazing!"
            percentage >= 75 -> "💪 Almost there! Keep going!"
            percentage >= 50 -> "🔥 Halfway done! You got this!"
            percentage >= 25 -> "👟 Great start! Keep moving!"
            else -> "🌱 Every step counts! Let's begin!"
        }
    }

    /**
     * Helper extension for rounding doubles
     */
    private fun Double.roundTo(decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return kotlin.math.round(this * multiplier) / multiplier
    }
}