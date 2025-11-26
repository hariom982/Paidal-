package com.example.paidal_stepcounterapp.RoomDB

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_stats_table")
data class UserStatsEntity(
    @PrimaryKey
    val id: Int = 1, // Single row
    val totalSteps: Int = 0,
    val totalDistance: Double = 0.0,
    val totalCalories: Int = 0,
    val totalCO2Saved: Double = 0.0,
    val totalTreesPlanted: Int = 0,
    val greenPoints: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis()
)