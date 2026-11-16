package com.drafteye.mlbb.core.data.di

import android.content.Context
import androidx.room.Room
import com.drafteye.mlbb.core.data.db.CounterDao
import com.drafteye.mlbb.core.data.db.DraftEyeDatabase
import com.drafteye.mlbb.core.data.db.HeroDao
import com.drafteye.mlbb.core.data.guidelines.HeroGuidelineDirectory
import com.drafteye.mlbb.core.data.guidelines.HeroGuidelineDirectoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DraftEyeDatabase =
        Room.databaseBuilder(context, DraftEyeDatabase::class.java, DraftEyeDatabase.FILE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideHeroDao(db: DraftEyeDatabase): HeroDao = db.heroDao()

    @Provides fun provideCounterDao(db: DraftEyeDatabase): CounterDao = db.counterDao()

    @Provides
    @Singleton
    fun provideHeroGuidelineDirectory(impl: HeroGuidelineDirectoryImpl): HeroGuidelineDirectory = impl
}
