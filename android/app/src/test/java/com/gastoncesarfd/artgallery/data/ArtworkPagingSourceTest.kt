package com.gastoncesarfd.artgallery.data

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import androidx.paging.PagingState
import com.gastoncesarfd.artgallery.FakeArtApi
import com.gastoncesarfd.artgallery.data.paging.ArtworkPagingSource
import com.gastoncesarfd.artgallery.httpError
import com.gastoncesarfd.artgallery.pageOf
import com.gastoncesarfd.artgallery.summary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ArtworkPagingSourceTest {
    private val api = FakeArtApi()
    private val source = ArtworkPagingSource(api, pageSize = 10)

    @Test
    fun `refresh pide la pagina 1 y devuelve claves correctas`() = runTest {
        val result = source.load(LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false))

        val page = result as LoadResult.Page
        assertEquals(10, page.data.size)
        assertNull(page.prevKey)
        assertEquals(2, page.nextKey)
        assertEquals(listOf(1 to 10), api.requestedPages)
    }

    @Test
    fun `append pide la pagina indicada y mantiene prevKey`() = runTest {
        val result = source.load(LoadParams.Append(key = 2, loadSize = 10, placeholdersEnabled = false))

        val page = result as LoadResult.Page
        assertEquals(1, page.prevKey)
        assertEquals(3, page.nextKey)
        assertEquals(11, page.data.first().id)
    }

    @Test
    fun `la ultima pagina no tiene nextKey`() = runTest {
        val result = source.load(LoadParams.Append(key = 3, loadSize = 10, placeholdersEnabled = false))

        val page = result as LoadResult.Page
        assertEquals(5, page.data.size) // 25 obras: la pagina 3 trae 21..25
        assertNull(page.nextKey)
    }

    @Test
    fun `un error de red se traduce en LoadResult Error`() = runTest {
        api.pageHandler = { _, _ -> throw IOException("sin conexion") }

        val result = source.load(LoadParams.Refresh(null, 10, false))

        assertTrue(result is LoadResult.Error)
        assertTrue((result as LoadResult.Error).throwable is IOException)
    }

    @Test
    fun `un error HTTP se traduce en LoadResult Error`() = runTest {
        api.pageHandler = { _, _ -> throw httpError(401) }

        val result = source.load(LoadParams.Refresh(null, 10, false))

        assertTrue(result is LoadResult.Error)
    }

    @Test
    fun `getRefreshKey usa la pagina mas cercana al ancla`() {
        val page = LoadResult.Page(data = listOf(summary(11)), prevKey = 1, nextKey = 3)
        val state = PagingState(
            pages = listOf(page),
            anchorPosition = 0,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0,
        )

        assertEquals(2, source.getRefreshKey(state))
    }

    @Test
    fun `getRefreshKey sin ancla devuelve null`() {
        val state = PagingState<Int, com.gastoncesarfd.artgallery.data.model.ArtworkSummary>(
            pages = emptyList(),
            anchorPosition = null,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0,
        )

        assertNull(source.getRefreshKey(state))
    }

    @Test
    fun `pageOf helper arma catalogo consistente`() {
        val last = pageOf(page = 3, pageSize = 10, totalItems = 25)
        assertEquals(5, last.items.size)
        assertEquals(false, last.hasNext)
    }
}
