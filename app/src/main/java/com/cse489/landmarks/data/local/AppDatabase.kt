package com.cse489.landmarks.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LandmarkEntity::class, DeletedLandmarkEntity::class, VisitEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun landmarkDao(): LandmarkDao
    abstract fun deletedLandmarkDao(): DeletedLandmarkDao
    abstract fun visitDao(): VisitDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "landmarks.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
