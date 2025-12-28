package com.example.paidal_stepcounterapp.dataModels

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import java.time.LocalDate

data class Achievement(
    val id: Int,
    val category: AchievementCategory,
    val name: String,
    val description: String,
    val reward: String,
    val icon: Int,
    val colorStart: Color,
    val colorEnd: Color,
    val unlocked: Boolean,
    val progress: Int,
    val rarity: Rarity,
    val motivation: String? = null,
    val certificate: String? = null,
    val impacts: AchievementImpacts?=null
    )

enum class AchievementCategory {
    DAILY, MONTHLY,ALL
}

enum class Rarity(val color: Color) {
    COMMON(Color(0xFF9CA3AF)),
    RARE(Color(0xFF60A5FA)),
    EPIC(Color(0xFFA78BFA)),
    LEGENDARY(Color(0xFFFBBF24))
}

data class DayData(
    val day: String,
    val steps: Int,
    val goal: Int = 10000,
    val date: LocalDate,
    val dayOfMonth: Int
)

enum class Tab {
    TODAY, WEEKLY, GOALS
}
data class AchievementImpacts(
    val environmental: List<String>,
    val health: List<String>,
    val economic: List<String>
)