package com.gastoncesarfd.artgallery.data.remote

/** Guarda el token de la sesión en memoria (se pierde al cerrar la app, a propósito: es una demo). */
class SessionManager {
    @Volatile
    var token: String? = null
        private set

    val isLoggedIn: Boolean get() = token != null

    fun start(token: String) {
        this.token = token
    }

    fun clear() {
        token = null
    }
}
