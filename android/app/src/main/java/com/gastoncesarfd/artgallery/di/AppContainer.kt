package com.gastoncesarfd.artgallery.di

import com.gastoncesarfd.artgallery.BuildConfig
import com.gastoncesarfd.artgallery.data.remote.SessionManager
import com.gastoncesarfd.artgallery.data.remote.createArtApi
import com.gastoncesarfd.artgallery.data.remote.createOkHttpClient
import com.gastoncesarfd.artgallery.data.repository.ArtworkRepository
import com.gastoncesarfd.artgallery.data.repository.AuthRepository

/** Inyección manual de dependencias (suficiente para una app de este tamaño). */
class AppContainer {
    val session = SessionManager()
    private val api = createArtApi(BuildConfig.API_BASE_URL, createOkHttpClient(session))
    val authRepository = AuthRepository(api, session)
    val artworkRepository = ArtworkRepository(api)
}
