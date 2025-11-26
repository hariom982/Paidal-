package com.example.paidal_stepcounterapp.viewModel

import android.app.Application
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.paidal_stepcounterapp.RoomDB.repository.AchievementRepository
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository
import kotlin.jvm.java

class StepViewModelFactory(
    private val stepRepository: StepRepository,
    private val achievementRepository: AchievementRepository,
    private val application: Application
) : ViewModelProvider.Factory {

    @RequiresApi(Build.VERSION_CODES.O)
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StepViewModel::class.java)) {
            return StepViewModel(stepRepository, achievementRepository, application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}