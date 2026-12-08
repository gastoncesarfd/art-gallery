package com.gastoncesarfd.artgallery.data

import com.gastoncesarfd.artgallery.FakeArtApi
import com.gastoncesarfd.artgallery.data.remote.SessionManager
import com.gastoncesarfd.artgallery.data.repository.ArtworkRepository
import com.gastoncesarfd.artgallery.data.repository.AuthRepository
import com.gastoncesarfd.artgallery.data.repository.LoginResult
import com.gastoncesarfd.artgallery.httpError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AuthRepositoryTest {
    private val api = FakeArtApi()
    private val session = SessionManager()
    private val repository = AuthRepository(api, session)

    @Test
    fun `login exitoso guarda el token en la sesion`() = runTest {
        val result = repository.login("test", "test")

        assertEquals(LoginResult.Success, result)
        assertEquals("token-123", session.token)
        assertTrue(session.isLoggedIn)
    }

    @Test
    fun `401 es credenciales invalidas y no abre sesion`() = runTest {
        api.loginHandler = { throw httpError(401) }

        assertEquals(LoginResult.InvalidCredentials, repository.login("test", "mala"))
        assertNull(session.token)
    }

    @Test
    fun `otro codigo HTTP es error desconocido`() = runTest {
        api.loginHandler = { throw httpError(500) }

        assertEquals(LoginResult.UnknownError, repository.login("test", "test"))
    }

    @Test
    fun `sin conexion es error de red`() = runTest {
        api.loginHandler = { throw IOException("timeout") }

        assertEquals(LoginResult.NetworkError, repository.login("test", "test"))
    }

    @Test
    fun `logout limpia la sesion`() = runTest {
        repository.login("test", "test")
        repository.logout()

        assertFalse(session.isLoggedIn)
    }
}

class ArtworkRepositoryTest {
    private val api = FakeArtApi()
    private val repository = ArtworkRepository(api)

    @Test
    fun `artwork devuelve el detalle`() = runTest {
        val result = repository.artwork(7)

        assertTrue(result.isSuccess)
        assertEquals(7, result.getOrThrow().id)
        assertEquals("Museo 7", result.getOrThrow().museum)
    }

    @Test
    fun `artwork con error de red devuelve failure`() = runTest {
        api.detailHandler = { throw IOException("sin red") }

        assertTrue(repository.artwork(1).isFailure)
    }

    @Test
    fun `artwork 404 devuelve failure`() = runTest {
        api.detailHandler = { throw httpError(404) }

        assertTrue(repository.artwork(999).isFailure)
    }
}
