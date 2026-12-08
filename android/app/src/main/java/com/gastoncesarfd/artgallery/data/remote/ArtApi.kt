package com.gastoncesarfd.artgallery.data.remote

import com.gastoncesarfd.artgallery.data.model.ArtworkDetail
import com.gastoncesarfd.artgallery.data.model.ArtworkPage
import com.gastoncesarfd.artgallery.data.model.LoginRequest
import com.gastoncesarfd.artgallery.data.model.LoginResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ArtApi {
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("api/v1/artworks")
    suspend fun getArtworks(
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
    ): ArtworkPage

    @GET("api/v1/artworks/{id}")
    suspend fun getArtwork(@Path("id") id: Int): ArtworkDetail
}
