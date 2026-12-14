package com.example.wol.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DeviceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WolDatabase : RoomDatabase() {

    abstract fun deviceDao(): DeviceDao

    companion object {
        @Volatile
        private var INSTANCE: WolDatabase? = null

        fun getInstance(context: Context): WolDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WolDatabase::class.java,
                    "wake_on_lan.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
