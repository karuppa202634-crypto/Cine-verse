package com.example.data.tmdb

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object TmdbClient {
    private const val BASE_URL = "https://api.themoviedb.org/3/"
    private const val PLACEHOLDER_KEY = "MY_TMDB_API_KEY"

    val apiKey: String
        get() = runCatching { BuildConfig.TMDB_API_KEY }.getOrDefault("").trim()

    val isConfigured: Boolean
        get() = apiKey.isNotEmpty() &&
            !apiKey.equals(PLACEHOLDER_KEY, ignoreCase = true) &&
            !apiKey.startsWith("YOUR_", ignoreCase = true)

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val key = apiKey
                val reqBuilder = original.newBuilder()
                    .header("Accept", "application/json")
                // Support both TMDB v4 Bearer Read Access Tokens (JWT) and v3 API keys seamlessly.
                val finalRequest = if (key.count { it == '.' } >= 2 && key.length > 80) {
                    reqBuilder.header("Authorization", "Bearer $key").build()
                } else {
                    val newUrl = original.url.newBuilder()
                        .addQueryParameter("api_key", key)
                        .build()
                    reqBuilder.url(newUrl).build()
                }
                chain.proceed(finalRequest)
            }
            .addInterceptor(logging)
            .build()
    }

    val api: TmdbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TmdbApiService::class.java)
    }
}
