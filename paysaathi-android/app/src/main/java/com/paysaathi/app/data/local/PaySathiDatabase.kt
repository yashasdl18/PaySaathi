package com.paysaathi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PaySathiDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    companion object {
        private const val DATABASE_NAME = "paysathi_local.db"

        @Volatile
        private var instance: PaySathiDatabase? = null

        fun getInstance(context: Context): PaySathiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaySathiDatabase::class.java,
                    DATABASE_NAME,
                )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
