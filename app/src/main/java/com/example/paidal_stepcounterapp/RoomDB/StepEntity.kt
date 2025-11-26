package com.example.paidal_stepcounterapp.RoomDB

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "steps_table")
data class StepEntity(
    @PrimaryKey
    val date: String, // Format: "2024-11-22"
    val steps: Int,
    val distance: Double,
    val calories: Int,
    val co2Saved: Double,
    val goalMet: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)