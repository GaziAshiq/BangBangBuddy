package com.drafteye.mlbb.core.network.di

import com.drafteye.mlbb.core.network.EnigmaStore
import com.drafteye.mlbb.core.network.HmacSigningInterceptor
import com.drafteye.mlbb.core.network.MoontonApi
import com.drafteye.mlbb.core.network.MoontonConstants
import com.drafteye.mlbb.core.network.RequestBodies
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideEnigmaStore(apiLazy: Lazy<MoontonApi>): EnigmaStore = EnigmaStore(
        fetcher = {
            val envelope = apiLazy.get().basev4()
            val key = envelope.data?.server?.enigma
            requireNotNull(key) { "basev4 returned no enigma (code=${envelope.code})" }
            key
        },
    )

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        enigmaStore: EnigmaStore,
        json: Json,
        logging: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HmacSigningInterceptor(enigmaStore, json))
        .addInterceptor(logging)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(MoontonConstants.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory(MoontonConstants.CONTENT_TYPE_JSON.toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideMoontonApi(retrofit: Retrofit): MoontonApi = retrofit.create(MoontonApi::class.java)
}
