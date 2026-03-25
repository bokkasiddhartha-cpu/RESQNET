package com.example.resqnet.backend

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class BackendClient(private val sessionStore: SessionStore) {
    private val authInterceptor = Interceptor { chain ->
        val jwt = sessionStore.jwt()
        val request = if (jwt.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder().addHeader("Authorization", "Bearer $jwt").build()
        }
        chain.proceed(request)
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        .build()

    val api: ResQnetApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .client(httpClient)
        .build()
        .create(ResQnetApi::class.java)

    fun openAlertsSocket(listener: WebSocketListener): WebSocket {
        val req: Request = Request.Builder().url(ALERTS_WS_URL).build()
        return httpClient.newWebSocket(req, listener)
    }

    companion object {
        private const val BASE_URL = "https://api.resqnet.ai/v1/"
        private const val ALERTS_WS_URL = "wss://api.resqnet.ai/v1/alerts/stream"
    }
}

