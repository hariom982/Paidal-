package com.example.paidal_stepcounterapp

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.work.*
import com.example.paidal_stepcounterapp.RoomDB.database.AppDatabase
import com.example.paidal_stepcounterapp.RoomDB.repository.StepRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class DailyResetWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(applicationContext)
            val stepRepository = StepRepository(database.stepDao())

            // Get current date
            val today = LocalDate.now().toString()
            val yesterday = LocalDate.now().minusDays(1).toString()

            // Check if yesterday's data exists
            val yesterdaySteps = database.stepDao().getStepByDate(yesterday)

            if (yesterdaySteps != null) {
                // Save yesterday's final count
                android.util.Log.d("DailyResetWorker", "Yesterday's steps: ${yesterdaySteps.steps}")
            }

            // Create today's entry with 0 steps
            val todayEntry = database.stepDao().getStepByDate(today)
            if (todayEntry == null) {
                stepRepository.updateTodaySteps(0)
                android.util.Log.d("DailyResetWorker", "Created new entry for today: $today")
            }

            // Clean old records (older than 90 days)
            stepRepository.deleteOldRecords()

            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("DailyResetWorker", "Error in daily reset", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "daily_reset_work"

        fun scheduleDailyReset(context: Context) {
            val currentDate = java.util.Calendar.getInstance()
            val dueDate = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)

                // If it's already past midnight, schedule for tomorrow
                if (before(currentDate)) {
                    add(java.util.Calendar.DATE, 1)
                }
            }

            val timeDiff = dueDate.timeInMillis - currentDate.timeInMillis

            val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyResetWorker>(
                1, TimeUnit.DAYS
            )
                .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(false)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                dailyWorkRequest
            )

            android.util.Log.d("DailyResetWorker", "Scheduled daily reset at midnight")
        }
    }
}