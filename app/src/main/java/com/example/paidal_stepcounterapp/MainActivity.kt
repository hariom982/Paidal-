package com.example.paidal_stepcounterapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.paidal_stepcounterapp.StepCounterService
import com.example.paidal_stepcounterapp.ui.theme.PaidalStepCounterAppTheme
import com.example.paidal_stepcounterapp.viewModel.StepViewModel
import com.example.paidal_stepcounterapp.viewModel.StepViewModelFactory

class MainActivity : ComponentActivity() {

    // Manual DI using your PaidalApplication
    private val viewModel: StepViewModel by viewModels {
        StepViewModelFactory(
            (application as PaidalApplication).stepRepository,
            (application as PaidalApplication).achievementRepository,
            application
        )
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startStepCounterService()
        }
        // If denied, steps will still show from last saved data (thanks to SharedPreferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Start the foreground service FIRST — this is your single source of truth
        startStepCounterService()

        // Request permission (required on Android 10+)
        requestActivityRecognitionPermission()

        setContent {
            PaidalStepCounterAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Collect all live data from ViewModel
                    val steps by viewModel.todaySteps.collectAsState()
                    val distance by viewModel.distance.collectAsState()
                    val calories by viewModel.calories.collectAsState()
                    val co2Saved by viewModel.co2Saved.collectAsState()
                    val streak by viewModel.currentStreak.collectAsState()
                    val greenPoints by viewModel.greenPoints.collectAsState()
                    val trees by viewModel.totalTreesPlanted.collectAsState()
                    val weeklyData by viewModel.weeklyData.collectAsState()
                    val achievements by viewModel.achievements.collectAsState()

                    EcoStepsApp(
                        todaySteps = viewModel.todaySteps,
                        distance = viewModel.distance,
                        calories = viewModel.calories,
                        co2Saved = viewModel.co2Saved,
                        currentStreak = viewModel.currentStreak,
                        greenPoints = viewModel.greenPoints,
                        totalTreesPlanted = viewModel.totalTreesPlanted,
                        weeklyDataFlow = viewModel.weeklyData,
                        achievementsFlow = viewModel.achievements
                    )
                }
            }
        }
    }

    private fun startStepCounterService() {
        val intent = Intent(this, StepCounterService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun requestActivityRecognitionPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return

        val permission = Manifest.permission.ACTIVITY_RECOGNITION

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            // Already granted
            return
        } else {
            permissionLauncher.launch(permission)
        }
    }
}