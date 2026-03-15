package com.example.twinmind.di

import android.content.Context
import androidx.room.Room
import com.example.twinmind.roomLocal.AppDatabase
import com.example.twinmind.roomLocal.TwinMindDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "twinmind_db"
        ).build()
    }

    @Provides
    fun provideTwinMindDao(database: AppDatabase): TwinMindDao {
        return database.twinMindDao()
    }
}