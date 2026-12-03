package com.shivaji.proplayer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VideoHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ProPlayerDatabase : RoomDatabase() {
    abstract fun proPlayerDao(): ProPlayerDao

    companion object {
        @Volatile
        private var INSTANCE: ProPlayerDatabase? = null

        fun getDatabase(context: Context): ProPlayerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ProPlayerDatabase::class.java,
                    "proplayer_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
