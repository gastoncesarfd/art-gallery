package com.gastoncesarfd.artgallery.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.gastoncesarfd.artgallery.data.model.ArtworkSummary
import com.gastoncesarfd.artgallery.data.remote.ArtApi
import retrofit2.HttpException
import java.io.IOException

const val PAGE_SIZE = 10

/** Pagina el listado contra la API: pide `page` y `pageSize` a medida que se hace scroll. */
class ArtworkPagingSource(
    private val api: ArtApi,
    private val pageSize: Int = PAGE_SIZE,
) : PagingSource<Int, ArtworkSummary>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ArtworkSummary> {
        val page = params.key ?: 1
        return try {
            val response = api.getArtworks(page = page, pageSize = pageSize)
            LoadResult.Page(
                data = response.items,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (response.hasNext) page + 1 else null,
            )
        } catch (e: IOException) {
            LoadResult.Error(e)
        } catch (e: HttpException) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, ArtworkSummary>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.let { it.prevKey?.plus(1) ?: it.nextKey?.minus(1) }
        }
}
