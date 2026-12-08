package com.gastoncesarfd.artgallery.data

import com.gastoncesarfd.artgallery.data.model.LoginRequest
import com.gastoncesarfd.artgallery.data.remote.SessionManager
import com.gastoncesarfd.artgallery.data.remote.createArtApi
import com.gastoncesarfd.artgallery.data.remote.createOkHttpClient
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Prueba la capa HTTP completa (Retrofit + kotlinx.serialization + interceptor) contra un server falso. */
class NetworkModuleTest {
    private lateinit var server: MockWebServer
    private val session = SessionManager()

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
    }

    @After
    fun tearDown() = server.shutdown()

    private fun api() = createArtApi(server.url("/").toString(), createOkHttpClient(session))

    private fun json(body: String) =
        MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    @Test
    fun `login envia POST con JSON y parsea la respuesta`() = runTest {
        server.enqueue(
            json("""{"token":"abc","tokenType":"Bearer","expiresIn":3600,"user":{"id":1,"username":"test"}}""")
        )

        val response = api().login(LoginRequest("test", "test"))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/auth/login", request.path)
        assertEquals("""{"username":"test","password":"test"}""", request.body.readUtf8())
        assertEquals("abc", response.token)
        assertEquals("test", response.user.username)
    }

    @Test
    fun `getArtworks manda page y pageSize y parsea la pagina ignorando campos nuevos`() = runTest {
        server.enqueue(
            json(
                """{"page":2,"pageSize":10,"totalItems":50,"totalPages":5,"hasNext":true,"campoNuevo":1,
                    "items":[{"id":11,"title":"T","author":"A","year":"1500","technique":"Óleo",
                    "dimensions":"1 × 1 cm","imageUrl":"https://x/y.jpg"}]}"""
            )
        )

        val page = api().getArtworks(page = 2, pageSize = 10)

        assertEquals("/api/v1/artworks?page=2&pageSize=10", server.takeRequest().path)
        assertEquals(50, page.totalItems)
        assertEquals(true, page.hasNext)
        assertEquals("Óleo", page.items.single().technique)
    }

    @Test
    fun `getArtwork arma la ruta con el id y parsea el detalle`() = runTest {
        server.enqueue(
            json(
                """{"id":3,"title":"T","author":"A","year":"1500","technique":"Óleo","dimensions":"1 × 1 cm",
                    "museum":"M","description":"D","imageUrl":"https://x/y.jpg"}"""
            )
        )

        val detail = api().getArtwork(3)

        assertEquals("/api/v1/artworks/3", server.takeRequest().path)
        assertEquals("M", detail.museum)
    }

    @Test
    fun `el interceptor agrega el Bearer token solo cuando hay sesion`() = runTest {
        val body = """{"page":1,"pageSize":10,"totalItems":0,"totalPages":0,"hasNext":false,"items":[]}"""
        server.enqueue(json(body))
        server.enqueue(json(body))

        api().getArtworks(1, 10)
        assertNull(server.takeRequest().getHeader("Authorization"))

        session.start("mi-token")
        api().getArtworks(1, 10)
        assertEquals("Bearer mi-token", server.takeRequest().getHeader("Authorization"))
    }
}
