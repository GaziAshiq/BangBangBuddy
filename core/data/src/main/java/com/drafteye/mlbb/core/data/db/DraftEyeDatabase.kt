package com.drafteye.mlbb.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [HeroEntity::class, CounterEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class DraftEyeDatabase : RoomDatabase() {
    abstract fun heroDao(): HeroDao
    abstract fun counterDao(): CounterDao

    companion object {
        const val FILE_NAME = "drafteye.db"
    }
}
