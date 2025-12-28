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
import androidx.core.app.NotificationCompat
import com.example.paidal_stepcounterapp.RoomDB.database.AppDatabase
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository

import kotlinx.coroutines.*

class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepCounterSensor: Sensor? = null
    private lateinit var stepRepository: StepRepository

    private var sessionStartSteps = 0  // Baseline from device boot
    private var currentSteps = 0        // TODAY'S steps only
    private var lastNotificationUpdate = 0L

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val NOTIFICATION_ID = 1001
    private val CHANNEL_ID = "step_counter_channel"
    private val DAILY_GOAL = 10000
    private val NOTIFICATION_UPDATE_INTERVAL = 1000L

    override fun onCreate() {
        super.onCreate()

        try {

            // Start foreground service with current steps
            startForeground(NOTIFICATION_ID, createNotification(0))

            android.util.Log.d("StepCounterService", "🚀 Service starting...")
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

            updateNotification(currentSteps)

            // Register sensor listener
            stepCounterSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
                android.util.Log.d("StepCounterService", "✅ Sensor registered")
            } ?: run {
                android.util.Log.e("StepCounterService", "❌ No step sensor available!")
            }

            android.util.Log.d("StepCounterService", "✅ Service started - Current: $currentSteps, Session: $sessionStartSteps")
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Error in onCreate", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        android.util.Log.d("StepCounterService", "📱 onStartCommand")
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return

        val totalStepsFloat = event.values[0]
        val totalSteps = totalStepsFloat.toInt()

        val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
        val today = DateUtils.getCurrentDate()

        // Load saved data
        val savedDate = prefs.getString("last_date", "") ?: ""
        val savedBaseline = prefs.getInt("baseline_steps", -1)
        val savedDailySteps = prefs.getInt("daily_steps", 0)

        var newBaseline = savedBaseline
        var newDailySteps = savedDailySteps

        // CASE 1: Brand new install OR data corrupted
        if (savedDate.isEmpty() || savedBaseline == -1) {
            newBaseline = totalSteps
            newDailySteps = 0
            android.util.Log.d("StepService", "Fresh start - setting baseline: $totalSteps")
        }
        // CASE 2: New day detected!
        else if (savedDate != today) {
            android.util.Log.d("StepService", "New day! Old: $savedDate → Today: $today")

            // Save yesterday's final steps to database
            if (currentSteps > 0) {
                serviceScope.launch {
                    stepRepository.updateTodaySteps(currentSteps)
                }
            }

            // CRITICAL: Always use CURRENT totalSteps as new baseline on new day
            newBaseline = totalSteps
            newDailySteps = 0

            android.util.Log.d("StepService", "Midnight reset → New baseline: $totalSteps")
        }
        // CASE 3: Same day, but phone was rebooted?
        else if (totalSteps < savedBaseline) {
            android.util.Log.w("StepService", "Reboot detected! Recovering steps from database...")
            var recoveredSteps = 0
            // Read database safely without blocking main thread
            serviceScope.launch {
                recoveredSteps = stepRepository.getTodayStepCountSync()   // now allowed inside coroutine
                if (recoveredSteps>0) {
                    currentSteps = recoveredSteps
                    sessionStartSteps = totalSteps-recoveredSteps
                    updateNotification(currentSteps)
                    android.util.Log.d("StepService", "Reboot recovered from DB: $recoveredSteps steps")
                }
            }
            newBaseline = totalSteps
            newDailySteps = recoveredSteps
            android.util.Log.d("StepService", "Reboot recovered → Restored $recoveredSteps steps")
        }
        // CASE 4: Normal case - same day, no reboot
        else {
            newDailySteps = totalSteps - newBaseline
        }

        // Only update if changed
        if (newDailySteps != currentSteps || newBaseline != sessionStartSteps) {
            currentSteps = newDailySteps
            sessionStartSteps = newBaseline

            // Save everything
            prefs.edit()
                .putString("last_date", today)
                .putInt("baseline_steps", newBaseline)
                .putInt("daily_steps", newDailySteps)
                .apply()

            android.util.Log.d("StepService", "Steps: $currentSteps | Baseline: $newBaseline | Total: $totalSteps")

            // Update notification
            val now = System.currentTimeMillis()
            if (now - lastNotificationUpdate > NOTIFICATION_UPDATE_INTERVAL) {
                updateNotification(currentSteps)
                lastNotificationUpdate = now
            }

            // Save to DB every 100 steps
            if (currentSteps > 0 && currentSteps % 20 == 0) {
                serviceScope.launch { stepRepository.updateTodaySteps(currentSteps) }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed
    }

    /**
     * Check if new day and reset - CRASH SAFE
     */

    private fun loadSavedStepData() {
        val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
        val savedDate = prefs.getString("last_date", "") ?: ""
        val today = DateUtils.getCurrentDate()

        sessionStartSteps = prefs.getInt("baseline_steps", 0)
        currentSteps = prefs.getInt("daily_steps", 0)

        // If date changed or invalid baseline, we'll fix it on first sensor event
        android.util.Log.d("StepService", "Loaded → Date: $savedDate (today: $today), Baseline: $sessionStartSteps, Steps: $currentSteps")
    }

    private fun saveSessionStart(steps: Int) {
        try {
            val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
            prefs.edit().putInt("session_start", steps).apply()
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Error saving session start", e)
        }
    }

    private fun saveLastDate(date: String) {
        try {
            val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("last_saved_date", date).apply()
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Error saving date", e)
        }
    }

    private fun saveCurrentSteps(steps: Int) {
        try {
            val prefs = getSharedPreferences("step_prefs", Context.MODE_PRIVATE)
            prefs.edit().putInt("current_steps", steps).apply()
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Error saving current steps", e)
        }
    }

    private fun saveStepsToDatabase(steps: Int) {
        serviceScope.launch {
            try {
                stepRepository.updateTodaySteps(steps)
                android.util.Log.d("StepCounterService", "💾 Database saved: $steps steps")
            } catch (e: Exception) {
                android.util.Log.e("StepCounterService", "❌ Database error", e)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Step Counter",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows your daily step count"
                    setShowBadge(true)
                    enableLights(false)
                    enableVibration(false)
                }

                val manager = getSystemService(NotificationManager::class.java)
                manager?.createNotificationChannel(channel)
                android.util.Log.d("StepCounterService", "📢 Channel created")
            } catch (e: Exception) {
                android.util.Log.e("StepCounterService", "❌ Channel error", e)
            }
        }
    }

    private fun createNotification(steps: Int): Notification {
        return try {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("EcoSteps")
                .setContentText("${String.format("%,d", steps)} steps today 🌱")
                .setSmallIcon(R.drawable.walk)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Notification error", e)
            // Fallback simple notification
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("EcoSteps")
                .setContentText("$steps steps today 🌱")
                .setSmallIcon(R.drawable.walk)
                .setOngoing(true)
                .setSilent(true)
                .build()
        }
    }

    private fun updateNotification(steps: Int) {
        try {
            val notification = createNotification(steps)
            val manager = getSystemService(NotificationManager::class.java)
            manager?.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Update notification error", e)
        }
    }

    override fun onDestroy() {
        try {
            android.util.Log.d("StepCounterService", "🛑 Destroying service...")

            super.onDestroy()
            sensorManager.unregisterListener(this)

            // Save final count
            if (currentSteps > 0) {
                saveStepsToDatabase(currentSteps)
                serviceScope.launch {
                    stepRepository.updateTodaySteps(currentSteps)
                    android.util.Log.d("StepCounterService", "💾 Final DB save on destroy: $currentSteps steps")
                }
            }

            serviceScope.cancel()

            android.util.Log.d("StepCounterService", "✅ Service destroyed - Final: $currentSteps")
        } catch (e: Exception) {
            android.util.Log.e("StepCounterService", "❌ Destroy error", e)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

