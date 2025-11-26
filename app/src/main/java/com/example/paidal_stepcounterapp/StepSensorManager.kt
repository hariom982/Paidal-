package com.example.paidal_stepcounterapp

import android.content.Context
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StepSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepCounterSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val prefs: SharedPreferences = context.getSharedPreferences("step_prefs", Context.MODE_PRIVATE)

    // Keys for SharedPreferences
    private companion object {
        const val KEY_INITIAL_STEPS = "initial_steps"
        const val KEY_SESSION_START = "session_start"
        const val KEY_LAST_SAVED_DATE = "last_saved_date"
        const val TAG = "StepSensorManager"
    }

    // Store initial step count when app starts (device boot steps)
    private var initialStepCount: Int = prefs.getInt(KEY_INITIAL_STEPS, 0)
    private var sessionStartSteps: Int = prefs.getInt(KEY_SESSION_START, 0)

    // Real-time step count flow
    private val _stepCount = MutableStateFlow(0)
    val stepCount: StateFlow<Int> = _stepCount.asStateFlow()

    // Track if sensor is available
    private val _isSensorAvailable = MutableStateFlow(false)
    val isSensorAvailable: StateFlow<Boolean> = _isSensorAvailable.asStateFlow()

    init {
        _isSensorAvailable.value = stepCounterSensor != null || stepDetectorSensor != null

        if (!_isSensorAvailable.value) {
            Log.w(TAG, "No step sensor available on this device")
        }

        // Check if it's a new day, reset if needed
        checkAndResetForNewDay()
    }

    /**
     * Start listening to step sensor
     */
    fun startListening() {
        if (stepCounterSensor != null) {
            val registered = sensorManager.registerListener(
                this,
                stepCounterSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
            Log.d(TAG, "Step Counter registered: $registered")
        } else if (stepDetectorSensor != null) {
            val registered = sensorManager.registerListener(
                this,
                stepDetectorSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
            Log.d(TAG, "Step Detector registered: $registered")
        } else {
            Log.e(TAG, "No step sensors available")
        }
    }

    /**
     * Stop listening to save battery
     */
    fun stopListening() {
        sensorManager.unregisterListener(this)
        Log.d(TAG, "Sensor listener unregistered")
    }

    /**
     * Called when sensor detects steps
     */
    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_STEP_COUNTER -> {
                    // This gives total steps since device reboot
                    val totalSteps = it.values[0].toInt()

                    if (initialStepCount == 0) {
                        // First time - set baseline
                        initialStepCount = totalSteps
                        sessionStartSteps = totalSteps
                        saveInitialSteps(totalSteps)
                        Log.d(TAG, "Initial steps set: $totalSteps")
                    }

                    // Calculate steps for current session (today)
                    val currentSteps = totalSteps - sessionStartSteps
                    _stepCount.value = currentSteps.coerceAtLeast(0)

                    Log.d(TAG, "Total: $totalSteps, Session Start: $sessionStartSteps, Current: ${_stepCount.value}")
                }
                Sensor.TYPE_STEP_DETECTOR -> {
                    // This detects individual steps (fires once per step)
                    _stepCount.value += 1
                    Log.d(TAG, "Step detected, total: ${_stepCount.value}")
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d(TAG, "Sensor accuracy changed: $accuracy")
    }

    /**
     * Reset step count for new day
     */
    fun resetDailySteps(currentTotalSteps: Int) {
        sessionStartSteps = currentTotalSteps
        _stepCount.value = 0
        saveSessionStart(currentTotalSteps)
        saveLastDate(getCurrentDate())
        Log.d(TAG, "Daily steps reset. New session start: $sessionStartSteps")
    }

    /**
     * Check if it's a new day and reset if needed
     */
    private fun checkAndResetForNewDay() {
        val lastSavedDate = prefs.getString(KEY_LAST_SAVED_DATE, "")
        val currentDate = getCurrentDate()

        if (lastSavedDate != currentDate && lastSavedDate!!.isNotEmpty()) {
            // It's a new day, reset the counter
            Log.d(TAG, "New day detected. Last: $lastSavedDate, Current: $currentDate")
            // We'll reset when we get the first sensor reading
        }
    }

    /**
     * Manually add steps (for testing or manual input)
     */
    fun addManualSteps(steps: Int) {
        _stepCount.value += steps
        Log.d(TAG, "Manual steps added: $steps, Total: ${_stepCount.value}")
    }

    /**
     * Get current steps
     */
    fun getCurrentSteps(): Int {
        return _stepCount.value
    }

    // SharedPreferences helper methods
    private fun saveInitialSteps(steps: Int) {
        prefs.edit().putInt(KEY_INITIAL_STEPS, steps).apply()
    }

    private fun saveSessionStart(steps: Int) {
        prefs.edit().putInt(KEY_SESSION_START, steps).apply()
    }

    private fun saveLastDate(date: String) {
        prefs.edit().putString(KEY_LAST_SAVED_DATE, date).apply()
    }

    private fun getCurrentDate(): String {
        return java.time.LocalDate.now().toString()
    }
}