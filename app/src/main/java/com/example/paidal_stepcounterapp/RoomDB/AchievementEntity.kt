package com.example.paidal_stepcounterapp.RoomDB

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "achievements_table")
data class AchievementEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val reward: String,
    val unlocked: Boolean = false,
    val progress: Int = 0,
    val unlockedDate: String? = null,
    val rarity: String // "COMMON", "RARE", "EPIC", "LEGENDARY"
)