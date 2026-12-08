package com.gastoncesarfd.artgallery.data.repository

import com.gastoncesarfd.artgallery.data.model.LoginRequest
import com.gastoncesarfd.artgallery.data.remote.ArtApi
import com.gastoncesarfd.artgallery.data.remote.SessionManager
import retrofit2.HttpException
import java.io.IOException

sealed interface LoginResult {
    data object Success : LoginResult
    data object InvalidCredentials : LoginResult
    data object NetworkError : LoginResult
    data object UnknownError : LoginResult
}

class AuthRepository(
    private val api: ArtApi,
    private val session: SessionManager,
) {
    suspend fun login(username: String, password: String): LoginResult =
        try {
            val response = api.login(LoginRequest(username, password))
            session.start(response.token)
            LoginResult.Success
        } catch (e: HttpException) {
            if (e.code() == 401) LoginResult.InvalidCredentials else LoginResult.UnknownError
        } catch (e: IOException) {
            LoginResult.NetworkError
        }

    fun logout() = session.clear()
}
