package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WaterEntry::class],
    version = 1,
    exportSchema = false,
)
abstract class HydroDatabase : RoomDatabase() {
    abstract fun waterDao(): WaterDao

    companion object {
        @Volatile
        private var instance: HydroDatabase? = null

        fun getInstance(context: Context): HydroDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HydroDatabase::class.java,
                    "hydrodrop.db",
                ).build().also { instance = it }
            }
        }
    }
}
