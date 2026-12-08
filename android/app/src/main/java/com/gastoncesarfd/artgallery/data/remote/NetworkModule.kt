package com.gastoncesarfd.artgallery.data.remote

import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/** Wikimedia pide un User-Agent identificable para descargar imágenes. */
const val USER_AGENT = "ArtGalleryDemo/1.0 (https://github.com/gastoncesarfd/art-gallery)"

/** Agrega `Authorization: Bearer <token>` cuando hay sesión iniciada. */
class AuthInterceptor(private val session: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val token = session.token
        val request = if (token != null) {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            chain.request()
        }
        return chain.proceed(request)
    }
}

val appJson = Json { ignoreUnknownKeys = true }

fun createOkHttpClient(session: SessionManager): OkHttpClient =
    OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(session))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

fun createArtApi(baseUrl: String, client: OkHttpClient): ArtApi =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(appJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ArtApi::class.java)
