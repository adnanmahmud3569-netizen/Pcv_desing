package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PcbBoardEntity::class], version = 1, exportSchema = false)
abstract class PcbDatabase : RoomDatabase() {
    abstract fun boardDao(): PcbBoardDao

    companion object {
        @Volatile
        private var INSTANCE: PcbDatabase? = null

        fun getInstance(context: Context): PcbDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PcbDatabase::class.java,
                    "tracecraft_pcb.db"
                ).build().also { INSTANCE = it }
            }
    }
}
