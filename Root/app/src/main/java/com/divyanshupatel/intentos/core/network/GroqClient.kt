package com.divyanshupatel.intentos.core.network

import com.divyanshupatel.intentos.BuildConfig
import com.divyanshupatel.intentos.core.util.AppLogger
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object GroqClient {

    private const val TAG = "GroqClient"
    private const val BASE_URL = "https://api.groq.com/"

    private val loggingInterceptor =
            HttpLoggingInterceptor().apply {
                level =
                        if (BuildConfig.DEBUG) {
                            HttpLoggingInterceptor.Level.BODY
                        } else {
                            HttpLoggingInterceptor.Level.NONE
                        }
            }

    private val okHttpClient =
            OkHttpClient.Builder()
                    .addInterceptor(loggingInterceptor)
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .build()

    private val retrofit =
            Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()

    val apiService: GroqApiService = retrofit.create(GroqApiService::class.java)

    init {
        AppLogger.i(TAG, "GroqClient initialized: baseUrl=$BASE_URL, debug=${BuildConfig.DEBUG}")
    }

    fun getAuthHeader(): String = "Bearer ${BuildConfig.GROQ_API_KEY}"
}
