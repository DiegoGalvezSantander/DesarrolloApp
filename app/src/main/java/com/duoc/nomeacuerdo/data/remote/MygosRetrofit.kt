package com.duoc.nomeacuerdo.data.remote

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

object MygosRetrofit {
    private const val BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:Ml8tYmND/"
    private const val CACHE_TTL_SECONDS = 600

    private lateinit var cache: Cache

    fun init(context: Context) {
        val cacheSize = 20 * 1024 * 1024
        val cacheDir = File(context.cacheDir, "http_cache")
        cache = Cache(cacheDir, cacheSize.toLong())
    }

    fun clearCache() {
        if (::cache.isInitialized) {
            cache.evictAll()
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                val path = request.url.encodedPath

                if (request.method == "GET" && response.isSuccessful) {
                    when {
                        path.contains("/resena") -> {
                            response.newBuilder()
                                .header("Cache-Control", "no-cache, no-store")
                                .build()
                        }
                        path.contains("/usuario") || path.contains("/evento") -> {
                            response.newBuilder()
                                .header("Cache-Control", "public, max-age=$CACHE_TTL_SECONDS")
                                .build()
                        }
                        else -> response
                    }
                } else {
                    response
                }
            }
            .addInterceptor { chain ->
                val request = chain.request()
                var response = chain.proceed(request)
                var tryCount = 0
                var esperaMs = 1000L

                while (!response.isSuccessful && response.code == 429 && tryCount < 3) {
                    tryCount++
                    Thread.sleep(esperaMs)
                    esperaMs *= 2
                    response.close()
                    response = chain.proceed(request)
                }
                response
            }
            .build()
    }

    val api: MygosApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MygosApi::class.java)
    }
}