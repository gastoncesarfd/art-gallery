package com.gastoncesarfd.artgallery

import com.gastoncesarfd.artgallery.data.model.ArtworkDetail
import com.gastoncesarfd.artgallery.data.model.ArtworkPage
import com.gastoncesarfd.artgallery.data.model.ArtworkSummary
import com.gastoncesarfd.artgallery.data.model.LoginRequest
import com.gastoncesarfd.artgallery.data.model.LoginResponse
import com.gastoncesarfd.artgallery.data.model.UserDto
import com.gastoncesarfd.artgallery.data.remote.ArtApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.HttpException
import retrofit2.Response

/** Reemplaza Dispatchers.Main (necesario para viewModelScope en tests JVM). */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** API falsa con comportamiento configurable por test. */
class FakeArtApi : ArtApi {
    var loginHandler: suspend (LoginRequest) -> LoginResponse =
        { LoginResponse("token-123", "Bearer", 3600, UserDto(1, it.username)) }
    var pageHandler: suspend (page: Int, pageSize: Int) -> ArtworkPage =
        { page, size -> pageOf(page, size, totalItems = 25) }
    var detailHandler: suspend (Int) -> ArtworkDetail = { detail(it) }

    val requestedPages = mutableListOf<Pair<Int, Int>>()

    override suspend fun login(request: LoginRequest) = loginHandler(request)

    override suspend fun getArtworks(page: Int, pageSize: Int): ArtworkPage {
        requestedPages += page to pageSize
        return pageHandler(page, pageSize)
    }

    override suspend fun getArtwork(id: Int) = detailHandler(id)
}

fun summary(id: Int) = ArtworkSummary(
    id = id,
    title = "Obra $id",
    author = "Autor $id",
    year = "1500",
    technique = "Óleo sobre lienzo",
    dimensions = "100 × 100 cm",
    imageUrl = "https://example.org/$id.jpg",
)

fun detail(id: Int) = ArtworkDetail(
    id = id,
    title = "Obra $id",
    author = "Autor $id",
    year = "1500",
    technique = "Óleo sobre lienzo",
    dimensions = "100 × 100 cm",
    museum = "Museo $id",
    description = "Descripción de la obra $id",
    imageUrl = "https://example.org/$id-large.jpg",
)

/** Arma la página [page] de un catálogo de [totalItems] obras. */
fun pageOf(page: Int, pageSize: Int, totalItems: Int): ArtworkPage {
    val totalPages = (totalItems + pageSize - 1) / pageSize
    val from = (page - 1) * pageSize + 1
    val to = minOf(page * pageSize, totalItems)
    return ArtworkPage(
        page = page,
        pageSize = pageSize,
        totalItems = totalItems,
        totalPages = totalPages,
        hasNext = page < totalPages,
        items = (from..to).map(::summary),
    )
}

fun httpError(code: Int) = HttpException(
    Response.error<Any>(code, "{}".toResponseBody("application/json".toMediaType()))
)
