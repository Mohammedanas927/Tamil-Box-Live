package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.FavoriteEntity
import com.example.data.database.RecentEntity
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Channel
import com.example.data.model.Movie
import com.example.data.repository.TvRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TvViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TvRepository(application)

    // Exposed API Endpoint URL String
    private val _apiBaseUrl = MutableStateFlow(repository.getApiBaseUrl())
    val apiBaseUrl: StateFlow<String> = _apiBaseUrl.asStateFlow()

    // Banners state
    private val _bannersState = MutableStateFlow<UiState<List<Banner>>>(UiState.Loading)
    val bannersState: StateFlow<UiState<List<Banner>>> = _bannersState.asStateFlow()

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Active playing category filter
    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    // Favorites
    val favorites: StateFlow<List<FavoriteEntity>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recents Watch History
    val recents: StateFlow<List<RecentEntity>> = repository.recentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Categories
    val categories: StateFlow<List<Category>> = repository.getCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic Filtered Channels
    private val _channelsState = MutableStateFlow<UiState<List<Channel>>>(UiState.Loading)
    val channelsState: StateFlow<UiState<List<Channel>>> = _channelsState.asStateFlow()

    val filteredChannels: StateFlow<List<Channel>> = combine(
        repository.cachedChannelsFlow,
        _searchQuery,
        _selectedCategory
    ) { channels, query, category ->
        var list = channels
        if (query.isNotEmpty()) {
            list = list.filter {
                it.name.contains(query, ignoreCase = true) ||
                        (it.description?.contains(query, ignoreCase = true) ?: false)
            }
        }
        if (category != null && category.id != 1) { // 1 is usually "Live TV" (General), filter others
            list = list.filter {
                it.category.equals(category.name, ignoreCase = true)
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic Filtered Movies
    private val _moviesState = MutableStateFlow<UiState<List<Movie>>>(UiState.Loading)
    val moviesState: StateFlow<UiState<List<Movie>>> = _moviesState.asStateFlow()

    val filteredMovies: StateFlow<List<Movie>> = combine(
        repository.cachedMoviesFlow,
        _searchQuery,
        _selectedCategory
    ) { movies, query, category ->
        var list = movies
        if (query.isNotEmpty()) {
            list = list.filter {
                it.name.contains(query, ignoreCase = true) ||
                        (it.description?.contains(query, ignoreCase = true) ?: false)
            }
        }
        if (category != null && category.id != 2) { // if filtered by movies, or checking nested categorization
            // Option to segment movies if there are multiple genres
            list = list.filter {
                it.category.equals(category.name, ignoreCase = true) || category.slug == "movies"
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadBanners()
        refreshContent()
    }

    fun loadBanners() {
        viewModelScope.launch {
            repository.getBanners().collect {
                _bannersState.value = UiState.Success(it)
            }
        }
    }

    fun refreshContent() {
        viewModelScope.launch {
            _channelsState.value = UiState.Loading
            _moviesState.value = UiState.Loading

            val channelsResult = repository.refreshChannels()
            val moviesResult = repository.refreshMovies()

            if (channelsResult.isSuccess) {
                _channelsState.value = UiState.Success(emptyList()) // loaded through room Mapping
            } else {
                _channelsState.value = UiState.Error(channelsResult.exceptionOrNull()?.message ?: "Unknown channels error")
            }

            if (moviesResult.isSuccess) {
                _moviesState.value = UiState.Success(emptyList()) // loaded through room Mapping
            } else {
                _moviesState.value = UiState.Error(moviesResult.exceptionOrNull()?.message ?: "Unknown movies error")
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: Category?) {
        _selectedCategory.value = category
    }

    fun updateApiUrl(url: String) {
        repository.setApiBaseUrl(url)
        _apiBaseUrl.value = url
        loadBanners()
        refreshContent()
    }

    // --- Favorites Action ---
    fun toggleFavorite(itemId: Int, name: String, imageUrl: String, type: String, url: String, category: String, streamType: String) {
        viewModelScope.launch {
            if (repository.isFavoriteDirect(itemId, type)) {
                repository.removeFavorite(itemId, type)
            } else {
                repository.addFavorite(itemId, name, imageUrl, type, url, category, streamType)
            }
        }
    }

    // --- watch state logging ---
    fun registerPlayback(itemId: Int, name: String, imageUrl: String, type: String, url: String, category: String, streamType: String) {
        viewModelScope.launch {
            repository.addRecent(itemId, name, imageUrl, type, url, category, streamType)
        }
    }
}
