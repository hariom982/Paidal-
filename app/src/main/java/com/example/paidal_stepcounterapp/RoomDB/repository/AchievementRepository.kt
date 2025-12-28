package com.example.paidal_stepcounterapp.RoomDB.repository

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.paidal_stepcounterapp.RoomDB.AchievementEntity
import com.example.paidal_stepcounterapp.RoomDB.Dao.AchievementDao
import com.example.paidal_stepcounterapp.RoomDB.Dao.StepDao
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AchievementRepository(private val achievementDao: AchievementDao) {

    fun getAllAchievements(): Flow<List<AchievementEntity>> {
        return achievementDao.getAllAchievements()
    }

    suspend fun getUnlockedCount(): Int {
        return achievementDao.getUnlockedCount()
    }

    suspend fun unlockAchievement(id: Int) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        achievementDao.unlockAchievement(id, today)
    }

    suspend fun updateProgress(id: Int, progress: Int) {
        achievementDao.updateProgress(id, progress)
    }

    suspend fun initializeAchievements() {
        val achievements = createInitialAchievements()
        achievementDao.insertAllAchievements(achievements)
    }

    private fun createInitialAchievements(): List<AchievementEntity> {
        return listOf(
            AchievementEntity(1, "Day One Eco Starter", "DAILY",
                "Walk 10,000 steps in a single day", "1 Bonus Green Points",
                false, 0, null, "COMMON"),
            AchievementEntity(2, "Consistency Beginner", "DAILY",
                "Walk 10,000 steps for 3 days", "3 Bonus Green Points",
                false, 0, null, "COMMON"),
            AchievementEntity(3, "Eco Week Hero", "DAILY",
                "Walk 10,000 steps for 7 days in a row", "1 Virtual Sapling",
                false, 0, null, "RARE"),
            AchievementEntity(4, "Halfway Green Warrior", "MONTHLY",
                "Maintain 10,000 steps for 15 consecutive days", "+5 Green Points",
                false, 0, null, "RARE"),
            AchievementEntity(5, "Green Month Champion", "MONTHLY",
                "Maintain 10,000 steps for 30 days straight", "You have saved 700kg of carbon emission",
                false, 0, null, "EPIC"),
            // Add all 15 achievements here...
        )
    }
}