package com.example.gametracker.data.remote

import com.example.gametracker.BuildConfig
import com.google.gson.GsonBuilder
import kotlinx.coroutines.flow.first
import com.example.gametracker.data.session.SessionStore
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AuthInterceptor(private val session: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val token = kotlinx.coroutines.runBlocking { session.token.first() }
        val request = if (token != null) {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        } else chain.request()
        val response = chain.proceed(request)
        if (response.code == 401 && token != null) {
            kotlinx.coroutines.runBlocking { session.clear() }
        }
        return response
    }
}

object ApiClient {
    fun create(session: SessionStore): GameApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(session))
            .build()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().serializeNulls().create()))
            .build()
            .create(GameApi::class.java)
    }
}
