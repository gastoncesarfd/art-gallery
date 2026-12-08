package com.gastoncesarfd.artgallery.ui

import com.gastoncesarfd.artgallery.FakeArtApi
import com.gastoncesarfd.artgallery.MainDispatcherRule
import com.gastoncesarfd.artgallery.data.remote.SessionManager
import com.gastoncesarfd.artgallery.data.repository.ArtworkRepository
import com.gastoncesarfd.artgallery.data.repository.AuthRepository
import com.gastoncesarfd.artgallery.httpError
import com.gastoncesarfd.artgallery.ui.detail.DetailUiState
import com.gastoncesarfd.artgallery.ui.detail.DetailViewModel
import com.gastoncesarfd.artgallery.ui.home.HomeViewModel
import com.gastoncesarfd.artgallery.ui.login.LoginError
import com.gastoncesarfd.artgallery.ui.login.LoginViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class LoginViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakeArtApi()
    private val session = SessionManager()
    private val viewModel = LoginViewModel(AuthRepository(api, session))

    private fun fill(user: String = "test", pass: String = "test") {
        viewModel.onUsernameChange(user)
        viewModel.onPasswordChange(pass)
    }

    @Test
    fun `campos vacios muestran error y no llaman a la API`() = runTest {
        viewModel.onLoginClick()

        assertEquals(LoginError.EmptyFields, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `solo espacios en el usuario se considera vacio`() = runTest {
        fill(user = "   ")
        viewModel.onLoginClick()

        assertEquals(LoginError.EmptyFields, viewModel.state.value.error)
    }

    @Test
    fun `login exitoso marca loggedIn y abre sesion`() = runTest {
        fill()
        viewModel.onLoginClick()

        assertTrue(viewModel.state.value.loggedIn)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals("token-123", session.token)
    }

    @Test
    fun `credenciales incorrectas muestran error`() = runTest {
        api.loginHandler = { throw httpError(401) }
        fill(pass = "mala")
        viewModel.onLoginClick()

        assertEquals(LoginError.InvalidCredentials, viewModel.state.value.error)
        assertFalse(viewModel.state.value.loggedIn)
    }

    @Test
    fun `sin red muestra error de red`() = runTest {
        api.loginHandler = { throw IOException() }
        fill()
        viewModel.onLoginClick()

        assertEquals(LoginError.Network, viewModel.state.value.error)
    }

    @Test
    fun `error 500 muestra error desconocido`() = runTest {
        api.loginHandler = { throw httpError(500) }
        fill()
        viewModel.onLoginClick()

        assertEquals(LoginError.Unknown, viewModel.state.value.error)
    }

    @Test
    fun `mientras espera la respuesta isLoading es true y se ignoran taps repetidos`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        api.loginHandler = {
            calls++
            gate.await()
            com.gastoncesarfd.artgallery.data.model.LoginResponse(
                "t", "Bearer", 1, com.gastoncesarfd.artgallery.data.model.UserDto(1, it.username)
            )
        }
        fill()

        viewModel.onLoginClick()
        assertTrue(viewModel.state.value.isLoading)
        viewModel.onLoginClick() // ignorado
        gate.complete(Unit)

        assertEquals(1, calls)
        assertTrue(viewModel.state.value.loggedIn)
    }

    @Test
    fun `editar un campo limpia el error`() = runTest {
        viewModel.onLoginClick()
        assertEquals(LoginError.EmptyFields, viewModel.state.value.error)

        viewModel.onUsernameChange("t")

        assertNull(viewModel.state.value.error)
        assertEquals("t", viewModel.state.value.username)
    }
}

class DetailViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakeArtApi()

    @Test
    fun `carga el detalle al iniciar`() = runTest {
        val viewModel = DetailViewModel(5, ArtworkRepository(api))

        val state = viewModel.state.value as DetailUiState.Success
        assertEquals(5, state.artwork.id)
    }

    @Test
    fun `un error deja el estado en Error y reintentar lo recupera`() = runTest {
        var fail = true
        api.detailHandler = {
            if (fail) throw IOException("sin red")
            com.gastoncesarfd.artgallery.detail(it)
        }
        val viewModel = DetailViewModel(5, ArtworkRepository(api))
        assertEquals(DetailUiState.Error, viewModel.state.value)

        fail = false
        viewModel.load()

        assertTrue(viewModel.state.value is DetailUiState.Success)
    }
}

class HomeViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `logout cierra la sesion`() = runTest {
        val api = FakeArtApi()
        val session = SessionManager().also { it.start("tok") }
        val viewModel = HomeViewModel(ArtworkRepository(api), AuthRepository(api, session))

        viewModel.logout()

        assertFalse(session.isLoggedIn)
    }
}
