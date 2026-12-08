package com.gastoncesarfd.artgallery.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.gastoncesarfd.artgallery.data.model.ArtworkDetail
import com.gastoncesarfd.artgallery.data.model.ArtworkSummary
import com.gastoncesarfd.artgallery.data.paging.ArtworkPagingSource
import com.gastoncesarfd.artgallery.data.paging.PAGE_SIZE
import com.gastoncesarfd.artgallery.data.remote.ArtApi
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException

class ArtworkRepository(private val api: ArtApi) {

    /** Flujo paginado: carga on demand de a [PAGE_SIZE] obras. */
    fun artworks(): Flow<PagingData<ArtworkSummary>> =
        Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                initialLoadSize = PAGE_SIZE, // mismo tamaño que las páginas del backend
                enablePlaceholders = false,
            ),
            pagingSourceFactory = { ArtworkPagingSource(api) },
        ).flow

    suspend fun artwork(id: Int): Result<ArtworkDetail> =
        try {
            Result.success(api.getArtwork(id))
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(e)
        }
}
