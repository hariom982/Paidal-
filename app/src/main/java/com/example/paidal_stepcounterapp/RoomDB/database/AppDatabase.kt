package com.example.paidal_stepcounterapp.RoomDB.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.paidal_stepcounterapp.RoomDB.AchievementEntity
import com.example.paidal_stepcounterapp.RoomDB.Dao.AchievementDao
import com.example.paidal_stepcounterapp.RoomDB.Dao.StepDao
import com.example.paidal_stepcounterapp.RoomDB.Dao.UserStatsDao
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import com.example.paidal_stepcounterapp.RoomDB.UserStatsEntity

@Database(
    entities = [
        StepEntity::class,
        AchievementEntity::class,
        UserStatsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun stepDao(): StepDao
    abstract fun achievementDao(): AchievementDao
    abstract fun userStatsDao(): UserStatsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ecosteps_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}