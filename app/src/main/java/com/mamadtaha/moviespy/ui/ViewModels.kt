package com.mamadtaha.moviespy.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mamadtaha.moviespy.data.ApiClient
import com.mamadtaha.moviespy.data.Country
import com.mamadtaha.moviespy.data.Genre
import com.mamadtaha.moviespy.data.Season
import com.mamadtaha.moviespy.data.Title
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UiState<T>(
    val loading: Boolean = true,
    val data: T? = null,
    val error: String? = null
)

class HomeViewModel : ViewModel() {
    data class HomeData(val movies: List<Title>, val series: List<Title>, val topImdb: List<Title>)

    private val _state = MutableStateFlow(UiState<HomeData>())
    val state: StateFlow<UiState<HomeData>> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = UiState(loading = true)
        viewModelScope.launch {
            try {
                val movies = async { ApiClient.movies(sort = "year", page = 1) }
                val series = async { ApiClient.series(sort = "year", page = 1) }
                val top = async { ApiClient.movies(sort = "imdb", page = 1) }
                _state.value = UiState(
                    loading = false,
                    data = HomeData(movies.await(), series.await(), top.await())
                )
            } catch (e: Exception) {
                _state.value = UiState(loading = false, error = "بارگذاری ناموفق بود؛ اینترنت را بررسی کن.")
            }
        }
    }
}

class SearchViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState<List<Title>>(loading = false, data = emptyList()))
    val state: StateFlow<UiState<List<Title>>> = _state.asStateFlow()

    fun search(query: String) {
        if (query.isBlank()) return
        _state.value = UiState(loading = true)
        viewModelScope.launch {
            try {
                _state.value = UiState(loading = false, data = ApiClient.search(query.trim()))
            } catch (e: Exception) {
                _state.value = UiState(loading = false, error = "جستجو ناموفق بود؛ دوباره تلاش کن.")
            }
        }
    }
}

class GenresViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState<List<Genre>>())
    val state: StateFlow<UiState<List<Genre>>> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = UiState(loading = true)
        viewModelScope.launch {
            try {
                _state.value = UiState(loading = false, data = ApiClient.genres())
            } catch (e: Exception) {
                _state.value = UiState(loading = false, error = "بارگذاری ژانرها ناموفق بود.")
            }
        }
    }
}

class CountriesViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState<List<Country>>())
    val state: StateFlow<UiState<List<Country>>> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = UiState(loading = true)
        viewModelScope.launch {
            try {
                _state.value = UiState(loading = false, data = ApiClient.countries())
            } catch (e: Exception) {
                _state.value = UiState(loading = false, error = "بارگذاری کشورها ناموفق بود.")
            }
        }
    }
}

/** Paginated list: kind = genre_movie | genre_series | country | top_movie | new_series ... */
class ListViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState<List<Title>>())
    val state: StateFlow<UiState<List<Title>>> = _state.asStateFlow()

    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore.asStateFlow()

    private var kind: String = ""
    private var id: Int = 0
    private var page: Int = 1
    private var endReached: Boolean = false

    fun load(kind: String, id: Int) {
        if (this.kind == kind && this.id == id && _state.value.data != null) return
        this.kind = kind; this.id = id; page = 1; endReached = false
        _state.value = UiState(loading = true)
        viewModelScope.launch {
            try {
                val items = fetch(page)
                if (items.isEmpty()) endReached = true
                _state.value = UiState(loading = false, data = items)
            } catch (e: Exception) {
                _state.value = UiState(loading = false, error = "بارگذاری ناموفق بود؛ دوباره تلاش کن.")
            }
        }
    }

    fun retry() {
        val k = kind; val i = id
        kind = ""; load(k, i)
    }

    fun loadMore() {
        if (_loadingMore.value || endReached || _state.value.loading) return
        _loadingMore.value = true
        viewModelScope.launch {
            try {
                val items = fetch(page + 1)
                if (items.isEmpty()) {
                    endReached = true
                } else {
                    page += 1
                    val current = _state.value.data ?: emptyList()
                    _state.value = UiState(loading = false, data = current + items)
                }
            } catch (e: Exception) {
                // Ignore next-page errors so the current list stays on screen.
            } finally {
                _loadingMore.value = false
            }
        }
    }

    private suspend fun fetch(page: Int): List<Title> = when (kind) {
        "genre_movie" -> ApiClient.movies(genreId = id, sort = "created", page = page)
        "genre_series" -> ApiClient.series(genreId = id, sort = "created", page = page)
        "country" -> ApiClient.postersByCountry(countryId = id, sort = "created", page = page)
        "top_movie" -> ApiClient.movies(sort = "imdb", page = page)
        "new_movie" -> ApiClient.movies(sort = "year", page = page)
        "new_series" -> ApiClient.series(sort = "year", page = page)
        else -> ApiClient.movies(sort = "created", page = page)
    }
}

class DetailViewModel : ViewModel() {
    private val _seasons = MutableStateFlow(UiState<List<Season>>(loading = false, data = emptyList()))
    val seasons: StateFlow<UiState<List<Season>>> = _seasons.asStateFlow()
    private var loadedId: Int = -1

    fun loadSeasons(seriesId: Int) {
        if (loadedId == seriesId && _seasons.value.data?.isNotEmpty() == true) return
        loadedId = seriesId
        _seasons.value = UiState(loading = true)
        viewModelScope.launch {
            try {
                _seasons.value = UiState(loading = false, data = ApiClient.seasons(seriesId))
            } catch (e: Exception) {
                _seasons.value = UiState(loading = false, error = "بارگذاری فصل‌ها ناموفق بود.")
            }
        }
    }

    fun retrySeasons() {
        val id = loadedId; loadedId = -1; loadSeasons(id)
    }
}
