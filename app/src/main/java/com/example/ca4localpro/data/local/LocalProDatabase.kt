package com.example.ca4localpro.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        ProviderEntity::class,
        BookingEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LocalProDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun providerDao(): ProviderDao
    abstract fun bookingDao(): BookingDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: LocalProDatabase? = null

        fun getInstance(context: Context): LocalProDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LocalProDatabase::class.java,
                    "localpro_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
