package com.example.ui.state

import com.example.data.firebase.WatchlistItem
import com.example.data.tmdb.HomeFeedData
import com.example.data.tmdb.LanguageFilter
import com.example.data.tmdb.MovieDetail
import com.example.data.tmdb.MovieSummary
import com.example.data.tmdb.PersonSummary
import com.example.data.tmdb.TmdbGenreDto

enum class AppTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    WATCHLIST("Watchlist"),
    AI("Cinema AI")
}

enum class SearchMode(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    PEOPLE("Actors & Directors")
}

enum class WatchlistFilter(val label: String) {
    ALL("All Saved"),
    WATCH_LATER("Watch Later"),
    FAVORITES("Favorites")
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object MissingApiKey : HomeUiState
    data class Success(val feed: HomeFeedData) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

sealed interface MovieDetailUiState {
    data object Idle : MovieDetailUiState
    data object Loading : MovieDetailUiState
    data object MissingApiKey : MovieDetailUiState
    data class Success(val detail: MovieDetail) : MovieDetailUiState
    data class Error(val message: String) : MovieDetailUiState
}

sealed interface SearchContentState {
    data object Loading : SearchContentState
    data object MissingApiKey : SearchContentState
    data class Success(
        val movies: List<MovieSummary>,
        val people: List<PersonSummary>
    ) : SearchContentState
    data class Error(val message: String) : SearchContentState
}

data class SearchUiState(
    val query: String = "",
    val mode: SearchMode = SearchMode.ALL,
    val selectedLanguage: LanguageFilter = LanguageFilter.ALL,
    val selectedGenreId: Int? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    val selectedPerson: PersonSummary? = null,
    val personMovies: List<MovieSummary> = emptyList(),
    val isLoadingPersonMovies: Boolean = false,
    val content: SearchContentState = SearchContentState.Loading
)

sealed interface WatchlistUiState {
    data object Loading : WatchlistUiState
    data class Success(val items: List<WatchlistItem>) : WatchlistUiState
    data class Error(val message: String) : WatchlistUiState
}

data class ChatDisplayMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class CinemaAiUiState(
    val messages: List<ChatDisplayMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val isClearing: Boolean = false
)
