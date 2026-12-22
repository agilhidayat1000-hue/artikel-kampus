package com.example.artikelkampus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.artikelkampus.data.PostDto
import com.example.artikelkampus.data.PostRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PostViewModel(
    private val repository: PostRepository = PostRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<PostUiState>(PostUiState.Loading)
    val uiState: StateFlow<PostUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _pesan = MutableSharedFlow<String>()
    val pesan: SharedFlow<String> = _pesan.asSharedFlow()

    private var fetchJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        muatPosts()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(350)
            muatPosts(showFullLoading = false)
        }
    }

    fun onCategorySelected(category: String) {
        if (_selectedCategory.value == category) return
        _selectedCategory.value = category
        muatPosts(showFullLoading = true)
    }

    fun resetFilter() {
        _searchQuery.value = ""
        _selectedCategory.value = "Semua"
        muatPosts(showFullLoading = true)
    }

    fun refreshPosts() {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _isRefreshing.value = true
            repository.ambilPosts(
                query = _searchQuery.value,
                category = _selectedCategory.value
            )
                .onSuccess { _uiState.value = PostUiState.Success(it) }
                .onFailure {
                    if (_uiState.value is PostUiState.Success) {
                        _pesan.emit(it.message ?: "Gagal menyegarkan data")
                    } else {
                        _uiState.value = PostUiState.Error(it.message ?: "Terjadi kesalahan")
                    }
                }
            _isRefreshing.value = false
        }
    }

    fun muatPosts(showFullLoading: Boolean = true) {
        fetchJob?.cancel()
        if (showFullLoading || _uiState.value !is PostUiState.Success) {
            _uiState.value = PostUiState.Loading
        }
        fetchJob = viewModelScope.launch {
            repository.ambilPosts(
                query = _searchQuery.value,
                category = _selectedCategory.value
            )
                .onSuccess { _uiState.value = PostUiState.Success(it) }
                .onFailure { _uiState.value = PostUiState.Error(it.message ?: "Terjadi kesalahan") }
        }
    }

    fun tambahPost(
        judul: String,
        isi: String,
        kategori: String,
        penulis: String,
        onSuccessCallback: () -> Unit = {}
    ) {
        val cleanJudul = judul.trim()
        val cleanIsi = isi.trim()
        val cleanPenulis = penulis.trim().ifBlank { "Mahasiswa" }

        if (cleanJudul.isBlank()) {
            viewModelScope.launch { _pesan.emit("Judul artikel tidak boleh kosong") }
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            repository.tambahPost(
                judul = cleanJudul,
                isi = cleanIsi,
                kategori = kategori,
                penulis = cleanPenulis
            )
                .onSuccess { baru ->
                    val currentFilter = _selectedCategory.value
                    val matchesFilter = currentFilter == "Semua" ||
                        currentFilter.equals(baru.category, ignoreCase = true)
                    val matchesSearch = _searchQuery.value.isBlank() ||
                        baru.title.contains(_searchQuery.value, ignoreCase = true) ||
                        baru.body.contains(_searchQuery.value, ignoreCase = true)

                    if (matchesFilter && matchesSearch) {
                        val lama = (_uiState.value as? PostUiState.Success)?.daftar ?: emptyList()
                        _uiState.value = PostUiState.Success(listOf(baru) + lama)
                    } else {
                        muatPosts(showFullLoading = false)
                    }
                    _pesan.emit("Artikel berhasil dipublikasikan")
                    onSuccessCallback()
                }
                .onFailure { _pesan.emit(it.message ?: "Gagal menambah artikel") }
            _isSubmitting.value = false
        }
    }

    fun ubahPost(
        post: PostDto,
        judul: String,
        isi: String,
        kategori: String,
        penulis: String,
        onSuccessCallback: () -> Unit = {}
    ) {
        val cleanJudul = judul.trim()
        val cleanIsi = isi.trim()
        val cleanPenulis = penulis.trim().ifBlank { "Mahasiswa" }

        if (cleanJudul.isBlank()) {
            viewModelScope.launch { _pesan.emit("Judul artikel tidak boleh kosong") }
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            repository.ubahPost(
                id = post.id,
                judul = cleanJudul,
                isi = cleanIsi,
                kategori = kategori,
                penulis = cleanPenulis,
                userId = post.userId
            )
                .onSuccess { updated ->
                    val lama = (_uiState.value as? PostUiState.Success)?.daftar ?: emptyList()
                    val currentFilter = _selectedCategory.value
                    val updatedList = if (
                        currentFilter == "Semua" ||
                        currentFilter.equals(updated.category, ignoreCase = true)
                    ) {
                        lama.map { if (it.id == updated.id) updated else it }
                    } else {
                        lama.filterNot { it.id == updated.id }
                    }
                    _uiState.value = PostUiState.Success(updatedList)
                    _pesan.emit("Artikel berhasil diperbarui")
                    onSuccessCallback()
                }
                .onFailure { _pesan.emit(it.message ?: "Gagal mengubah artikel") }
            _isSubmitting.value = false
        }
    }

    fun hapusPost(id: Int) {
        viewModelScope.launch {
            repository.hapusPost(id)
                .onSuccess {
                    val lama = (_uiState.value as? PostUiState.Success)?.daftar ?: emptyList()
                    _uiState.value = PostUiState.Success(lama.filterNot { it.id == id })
                    _pesan.emit("Artikel berhasil dihapus")
                }
                .onFailure { _pesan.emit(it.message ?: "Gagal menghapus artikel") }
        }
    }
}
