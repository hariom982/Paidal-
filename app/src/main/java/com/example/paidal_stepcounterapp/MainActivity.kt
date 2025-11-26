package com.example.paidal_stepcounterapp

import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.paidal_stepcounterapp.ui.theme.PaidalStepCounterAppTheme
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.paidal_stepcounterapp.viewModel.StepViewModel
import com.example.paidal_stepcounterapp.viewModel.StepViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: StepViewModel by viewModels {
        StepViewModelFactory(
            (application as PaidalApplication).stepRepository,
            (application as PaidalApplication).achievementRepository,
            application
        )
    }

    // Permission launcher
    @RequiresApi(Build.VERSION_CODES.O)
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            viewModel.startStepTracking()
        } else {
            // Show permission required dialog
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request activity recognition permission for Android 10+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED -> {
                    viewModel.startStepTracking()
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            }
        } else {
            viewModel.startStepTracking()
        }

        setContent {
            EcoStepsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F172A)
                ) {
                    // Collect real-time data from ViewModel
                    val steps by viewModel.todaySteps.collectAsState()
                    val distance by viewModel.distance.collectAsState()
                    val calories by viewModel.calories.collectAsState()
                    val co2Saved by viewModel.co2Saved.collectAsState()
                    val currentStreak by viewModel.currentStreak.collectAsState()
                    val greenPoints by viewModel.greenPoints.collectAsState()
                    val totalTreesPlanted by viewModel.totalTreesPlanted.collectAsState()
                    val weeklyData by viewModel.weeklyData.collectAsState()
                    val achievements by viewModel.achievements.collectAsState()

                    // Pass to UI
                    EcoStepsApp(
                        steps = steps,
                        distance = distance,
                        calories = calories,
                        co2Saved = co2Saved,
                        currentStreak = currentStreak,
                        greenPoints = greenPoints,
                        totalTreesPlanted = totalTreesPlanted,
                        weeklyData = weeklyData,
                        achievements = achievements
                    )
                }
            }
        }
    }
}
@Composable
fun EcoStepsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF10B981),
            secondary = Color(0xFF059669),
            background = Color(0xFF0F172A),
            surface = Color(0xFF1E293B)
        ),
        content = content
    )
}

