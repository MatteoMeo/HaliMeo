package it.halimeo.app.network

import it.halimeo.core.network.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun baseUrl(): String = normalize(BuildConfig.API_BASE_URL)

    private fun normalize(url: String) = url.trim().let { if (it.endsWith("/")) it else "$it/" }

    private val retrofit: Retrofit by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Retrofit.Builder()
            .baseUrl(baseUrl())
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val api: HaliMeoApi by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        retrofit.create(HaliMeoApi::class.java)
    }
}
