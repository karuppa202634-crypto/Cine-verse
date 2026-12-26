package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.tmdb.LanguageFilter
import com.example.data.tmdb.PersonSummary
import com.example.data.tmdb.TmdbRepository
import com.example.data.tmdb.TmdbResult
import com.example.ui.state.HomeUiState
import com.example.ui.state.MovieDetailUiState
import com.example.ui.state.SearchContentState
import com.example.ui.state.SearchMode
import com.example.ui.state.SearchUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MoviesViewModel(
    private val repository: TmdbRepository = TmdbRepository()
) : ViewModel() {

    private val _selectedHomeLanguage = MutableStateFlow(LanguageFilter.ALL)
    val selectedHomeLanguage: StateFlow<LanguageFilter> = _selectedHomeLanguage.asStateFlow()

    private val _homeState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _detailState = MutableStateFlow<MovieDetailUiState>(MovieDetailUiState.Idle)
    val detailState: StateFlow<MovieDetailUiState> = _detailState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private var homeJob: Job? = null
    private var searchJob: Job? = null
    private var detailJob: Job? = null
    private var personMoviesJob: Job? = null

    init {
        loadHomeFeed(LanguageFilter.ALL)
        loadGenresAndInitialSearch()
    }

    fun selectHomeLanguage(language: LanguageFilter) {
        if (_selectedHomeLanguage.value == language && _homeState.value is HomeUiState.Success) return
        _selectedHomeLanguage.value = language
        loadHomeFeed(language)
    }

    fun retryHome() {
        loadHomeFeed(_selectedHomeLanguage.value)
        if (_searchState.value.genres.isEmpty()) {
            loadGenresAndInitialSearch()
        }
    }

    private fun loadHomeFeed(language: LanguageFilter) {
        homeJob?.cancel()
        homeJob = viewModelScope.launch {
            _homeState.value = HomeUiState.Loading
            when (val result = repository.loadHomeFeed(language)) {
                is TmdbResult.Success -> {
                    _homeState.value = HomeUiState.Success(result.data)
                    if (_searchState.value.genres.isEmpty() && result.data.genres.isNotEmpty()) {
                        _searchState.update { it.copy(genres = result.data.genres) }
                    }
                }
                TmdbResult.MissingApiKey -> _homeState.value = HomeUiState.MissingApiKey
                is TmdbResult.Error -> _homeState.value = HomeUiState.Error(result.message)
            }
        }
    }

    private fun loadGenresAndInitialSearch() {
        viewModelScope.launch {
            when (val genreRes = repository.loadGenres()) {
                is TmdbResult.Success -> _searchState.update { it.copy(genres = genreRes.data) }
                else -> Unit
            }
            executeSearch(debounceMs = 0L)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchState.update { it.copy(query = query, selectedPerson = null, personMovies = emptyList()) }
        executeSearch(debounceMs = 350L)
    }

    fun onSearchModeChanged(mode: SearchMode) {
        _searchState.update { it.copy(mode = mode, selectedPerson = null, personMovies = emptyList()) }
    }

    fun onSearchLanguageChanged(language: LanguageFilter) {
        _searchState.update { it.copy(selectedLanguage = language, selectedPerson = null, personMovies = emptyList()) }
        executeSearch(debounceMs = 0L)
    }

    fun onSearchGenreChanged(genreId: Int?) {
        val nextGenre = if (_searchState.value.selectedGenreId == genreId) null else genreId
        _searchState.update { it.copy(selectedGenreId = nextGenre, selectedPerson = null, personMovies = emptyList()) }
        executeSearch(debounceMs = 0L)
    }

    fun retrySearch() {
        executeSearch(debounceMs = 0L)
    }

    fun openPersonCredits(person: PersonSummary) {
        personMoviesJob?.cancel()
        _searchState.update { it.copy(selectedPerson = person, isLoadingPersonMovies = true, personMovies = emptyList()) }
        personMoviesJob = viewModelScope.launch {
            when (val res = repository.getPersonMovies(person.id)) {
                is TmdbResult.Success -> {
                    _searchState.update { it.copy(personMovies = res.data, isLoadingPersonMovies = false) }
                }
                else -> {
                    _searchState.update { it.copy(isLoadingPersonMovies = false) }
                }
            }
        }
    }

    fun closePersonCredits() {
        personMoviesJob?.cancel()
        _searchState.update { it.copy(selectedPerson = null, personMovies = emptyList(), isLoadingPersonMovies = false) }
    }

    private fun executeSearch(debounceMs: Long) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val snapshot = _searchState.value
            _searchState.update { it.copy(content = SearchContentState.Loading) }
            when (val result = repository.search(snapshot.query, snapshot.selectedLanguage, snapshot.selectedGenreId)) {
                is TmdbResult.Success -> {
                    _searchState.update {
                        it.copy(
                            content = SearchContentState.Success(
                                movies = result.data.movies,
                                people = result.data.people
                            )
                        )
                    }
                }
                TmdbResult.MissingApiKey -> {
                    _searchState.update { it.copy(content = SearchContentState.MissingApiKey) }
                }
                is TmdbResult.Error -> {
                    _searchState.update { it.copy(content = SearchContentState.Error(result.message)) }
                }
            }
        }
    }

    fun loadMovieDetail(movieId: Int) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _detailState.value = MovieDetailUiState.Loading
            when (val result = repository.getMovieDetail(movieId)) {
                is TmdbResult.Success -> _detailState.value = MovieDetailUiState.Success(result.data)
                TmdbResult.MissingApiKey -> _detailState.value = MovieDetailUiState.MissingApiKey
                is TmdbResult.Error -> _detailState.value = MovieDetailUiState.Error(result.message)
            }
        }
    }

    fun clearMovieDetail() {
        detailJob?.cancel()
        _detailState.value = MovieDetailUiState.Idle
    }
}
