package com.gastoncesarfd.artgallery.ui.home

import androidx.lifecycle.ViewModel
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.lifecycle.viewModelScope
import com.gastoncesarfd.artgallery.data.model.ArtworkSummary
import com.gastoncesarfd.artgallery.data.repository.ArtworkRepository
import com.gastoncesarfd.artgallery.data.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class HomeViewModel(
    artworkRepository: ArtworkRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    /** Listado paginado; `cachedIn` lo conserva al rotar la pantalla. */
    val artworks: Flow<PagingData<ArtworkSummary>> =
        artworkRepository.artworks().cachedIn(viewModelScope)

    fun logout() = authRepository.logout()
}
