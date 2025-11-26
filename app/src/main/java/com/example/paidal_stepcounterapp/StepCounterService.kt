package com.example.paidal_stepcounterapp

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.example.paidal_stepcounterapp.RoomDB.database.AppDatabase
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository
import kotlinx.coroutines.*
import java.time.LocalDate

class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepCounterSensor: Sensor? = null
    private lateinit var stepRepository: StepRepository

    private var initialStepCount = 0
    private var sessionStartSteps = 0
    private var currentSteps = 0

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val NOTIFICATION_ID = 1001
    private val CHANNEL_ID = "step_counter_channel"

    override fun onCreate() {
        super.onCreate()

        // Initialize database and repository
        val database = AppDatabase.getDatabase(applicationContext)
        stepRepository = StepRepository(database.stepDao())

        // Initialize sensor
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        // Load saved data
        loadSavedStepData()

        // Create notification channel
        createNotificationChannel()

        // Start foreground service
        startForeground(NOTIFICATION_ID, createNotification(0))

        // Register sensor listener
        stepCounterSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }

        android.util.Log.d("StepCounterService", "Service started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY // Service will restart if killed
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalSteps = it.values[0].toInt()

                if (initialStepCount == 0) {
                    initialStepCount = totalSteps
                    sessionStartSteps = totalSteps
                    saveInitialSteps(totalSteps)
                }

                // Check if it's a new day
                checkAndResetForNewDay(totalSteps)

                // Calculate today's steps
                currentSteps = (totalSteps - sessionStartSteps).coerceAtLeast(0)

                // Update notification
                updateNotification(currentSteps)

                // Save to database every 50 steps
                if (currentSteps % 50 == 0) {
                    saveStepsToDatabase(currentSteps)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun checkAndResetForNewDay(currentTotalSteps: Int) {
        val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
        val lastSavedDate = prefs.getString("last_saved_date", "")
        val currentDate = LocalDate.now().toString()

        if (lastSavedDate != currentDate && lastSavedDate!!.isNotEmpty()) {
            // New day detected - reset
            android.util.Log.d("StepCounterService", "New day detected. Resetting...")

            // Save yesterday's final count
            serviceScope.launch {
                val yesterdaySteps = prefs.getInt("current_steps", 0)
                if (yesterdaySteps > 0) {
                    stepRepository.updateTodaySteps(yesterdaySteps)
                }
            }

            // Reset for new day
            sessionStartSteps = currentTotalSteps
            currentSteps = 0

            // Save new session start
            prefs.edit()
                .putInt("session_start", currentTotalSteps)
                .putInt("current_steps", 0)
                .putString("last_saved_date", currentDate)
                .apply()
        }
    }

    private fun loadSavedStepData() {
        val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
        initialStepCount = prefs.getInt("initial_steps", 0)
        sessionStartSteps = prefs.getInt("session_start", 0)
        currentSteps = prefs.getInt("current_steps", 0)

        android.util.Log.d("StepCounterService", "Loaded: initial=$initialStepCount, session=$sessionStartSteps, current=$currentSteps")
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun saveInitialSteps(steps: Int) {
        val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("initial_steps", steps)
            .putInt("session_start", steps)
            .putString("last_saved_date", LocalDate.now().toString())
            .apply()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun saveStepsToDatabase(steps: Int) {
        serviceScope.launch {
            try {
                stepRepository.updateTodaySteps(steps)

                // Also save to SharedPreferences
                getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("current_steps", steps)
                    .apply()

                android.util.Log.d("StepCounterService", "Saved $steps steps to database")
            } catch (e: Exception) {
                android.util.Log.e("StepCounterService", "Error saving steps", e)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Step Counter",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows your step count"
                setShowBadge(false)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(steps: Int): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("EcoSteps")
            .setContentText("$steps steps today 🌱")
            .setSmallIcon(R.drawable.walk) // Make sure you have this icon
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification(steps: Int) {
        val notification = createNotification(steps)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
        serviceScope.cancel()

        // Save final count
        saveStepsToDatabase(currentSteps)

        android.util.Log.d("StepCounterService", "Service destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}