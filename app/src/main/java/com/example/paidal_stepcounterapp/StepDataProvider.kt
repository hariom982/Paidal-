// StepDataProvider.kt
package com.example.paidal_stepcounterapp

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object StepDataProvider {

    private const val PREFS_NAME = "step_prefs"
    private const val KEY_DAILY_STEPS = "daily_steps"
    private const val KEY_LAST_DATE = "last_date"

    fun getTodaySteps(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = DateUtils.getCurrentDate()
        val savedDate = prefs.getString(KEY_LAST_DATE, "") ?: ""

        return if (savedDate == today) {
            prefs.getInt(KEY_DAILY_STEPS, 0)
        } else {
            0 // New day — service will update soon
        }
    }

    @Composable
    fun rememberTodaySteps(): State<Int> {
        val context = LocalContext.current
        return produceState(initialValue = getTodaySteps(context)) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == KEY_DAILY_STEPS || key == KEY_LAST_DATE) {
                    value = getTodaySteps(context)
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            value = getTodaySteps(context)

            awaitDispose {
                prefs.unregisterOnSharedPreferenceChangeListener(listener)
            }
        }
    }
}