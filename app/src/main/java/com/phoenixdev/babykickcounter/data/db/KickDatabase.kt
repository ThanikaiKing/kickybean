package com.phoenixdev.babykickcounter.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [SessionEntity::class, MovementEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class KickDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    companion object {
        const val NAME = "kicks.db"

        fun create(context: Context): KickDatabase =
            Room.databaseBuilder(context, KickDatabase::class.java, NAME).build()
    }
}
