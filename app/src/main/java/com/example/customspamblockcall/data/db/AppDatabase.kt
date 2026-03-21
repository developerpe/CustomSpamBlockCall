package com.example.customspamblockcall.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.customspamblockcall.data.db.dao.CallLogDao
import com.example.customspamblockcall.data.db.entity.CallLogEntity

@Database(entities = [CallLogEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun callLogDao(): CallLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spam_block_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
