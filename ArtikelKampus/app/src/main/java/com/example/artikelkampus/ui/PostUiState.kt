package com.example.artikelkampus.ui

import com.example.artikelkampus.data.PostDto

sealed interface PostUiState {
    data object Loading : PostUiState
    data class Success(val daftar: List<PostDto>) : PostUiState
    data class Error(val pesan: String) : PostUiState
}
