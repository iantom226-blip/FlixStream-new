package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object TmdbClient {
    private const val BASE_URL = "https://api.themoviedb.org/3/"
    private const val PLACEHOLDER_KEY = "MY_TMDB_API_KEY"

    fun hasValidApiKey(): Boolean {
        val key = BuildConfig.TMDB_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val key = BuildConfig.TMDB_API_KEY.trim()
        val requestBuilder = original.newBuilder()

        if (key.startsWith("eyJ")) {
            // Supports TMDB v4 Read Access Token
            requestBuilder.header("Authorization", "Bearer $key")
            requestBuilder.url(original.url)
        } else {
            // Standard TMDB v3 API Key query parameter
            val updatedUrl = original.url.newBuilder()
                .addQueryParameter("api_key", key)
                .build()
            requestBuilder.url(updatedUrl)
        }

        chain.proceed(requestBuilder.build())
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val apiService: TmdbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TmdbApiService::class.java)
    }
}
