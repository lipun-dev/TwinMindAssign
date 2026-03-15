package com.example.twinmind.di

import com.example.twinmind.networking.TwinMindApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://69b575f3be587338e715ebf6.mockapi.io/api/v1/") // Or Gemini equivalent
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideTwinMindApi(retrofit: Retrofit): TwinMindApi {
        return retrofit.create(TwinMindApi::class.java)
    }
}