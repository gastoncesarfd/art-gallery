package com.gastoncesarfd.artgallery.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gastoncesarfd.artgallery.data.model.ArtworkDetail
import com.gastoncesarfd.artgallery.data.repository.ArtworkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(val artwork: ArtworkDetail) : DetailUiState
    data object Error : DetailUiState
}

class DetailViewModel(
    private val artworkId: Int,
    private val repository: ArtworkRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = DetailUiState.Loading
        viewModelScope.launch {
            _state.value = repository.artwork(artworkId).fold(
                onSuccess = { DetailUiState.Success(it) },
                onFailure = { DetailUiState.Error },
            )
        }
    }
}
