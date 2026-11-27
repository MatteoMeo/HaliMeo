package it.halimeo.app.network

import android.content.Context
import it.halimeo.app.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    private lateinit var appContext: Context
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun initialize(context: Context) { appContext = context.applicationContext }

    fun baseUrl(): String = normalize(BuildConfig.API_BASE_URL)

    private fun normalize(url: String) = url.trim().let { if (it.endsWith("/")) it else "$it/" }

    // Retrofit and its service are immutable for the app lifetime: build once,
    // rather than recreating the Retrofit graph for every API access.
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
