package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.WatchlistCategory
import com.example.data.firebase.WatchlistItem
import com.example.data.firebase.WatchlistRepository
import com.example.data.tmdb.MovieSummary
import com.example.ui.state.WatchlistUiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchlistViewModel(
    private val repository: WatchlistRepository
) : ViewModel() {

    val uiState: StateFlow<WatchlistUiState> = repository.observeWatchlist()
        .map<List<WatchlistItem>, WatchlistUiState> { WatchlistUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(WatchlistUiState.Error(rootError.message ?: "Failed to load watchlist."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = WatchlistUiState.Loading
        )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun currentItemFor(movieId: Int): WatchlistItem? {
        val state = uiState.value as? WatchlistUiState.Success ?: return null
        return state.items.firstOrNull { it.tmdbId.toInt() == movieId }
    }

    fun toggleWatchLater(movie: MovieSummary) {
        viewModelScope.launch {
            val existing = currentItemFor(movie.id)
            val result = when {
                existing == null -> repository.saveMovie(movie, WatchlistCategory.WATCH_LATER)
                existing.categoryEnum == WatchlistCategory.WATCH_LATER -> repository.removeMovie(movie.id)
                existing.categoryEnum == WatchlistCategory.FAVORITE -> repository.updateCategory(movie.id, WatchlistCategory.BOTH)
                else -> repository.updateCategory(movie.id, WatchlistCategory.FAVORITE)
            }
            result.fold(
                onSuccess = {
                    val msg = when {
                        existing == null -> "Added \"${movie.title}\" to Watch Later"
                        existing.categoryEnum == WatchlistCategory.WATCH_LATER -> "Removed from Watchlist"
                        existing.categoryEnum == WatchlistCategory.FAVORITE -> "Added to Watch Later & Favorites"
                        else -> "Removed from Watch Later"
                    }
                    _events.tryEmit(msg)
                },
                onFailure = { e ->
                    _events.tryEmit(e.localizedMessage ?: "Could not update watchlist.")
                }
            )
        }
    }

    fun toggleFavorite(movie: MovieSummary) {
        viewModelScope.launch {
            val existing = currentItemFor(movie.id)
            val result = when {
                existing == null -> repository.saveMovie(movie, WatchlistCategory.FAVORITE)
                existing.categoryEnum == WatchlistCategory.FAVORITE -> repository.removeMovie(movie.id)
                existing.categoryEnum == WatchlistCategory.WATCH_LATER -> repository.updateCategory(movie.id, WatchlistCategory.BOTH)
                else -> repository.updateCategory(movie.id, WatchlistCategory.WATCH_LATER)
            }
            result.fold(
                onSuccess = {
                    val msg = when {
                        existing == null -> "Added \"${movie.title}\" to Favorites"
                        existing.categoryEnum == WatchlistCategory.FAVORITE -> "Removed from Favorites"
                        existing.categoryEnum == WatchlistCategory.WATCH_LATER -> "Marked as Favorite"
                        else -> "Removed from Favorites"
                    }
                    _events.tryEmit(msg)
                },
                onFailure = { e ->
                    _events.tryEmit(e.localizedMessage ?: "Could not update favorites.")
                }
            )
        }
    }

    fun removeMovie(movieId: Int, title: String) {
        viewModelScope.launch {
            repository.removeMovie(movieId).fold(
                onSuccess = { _events.tryEmit("Removed \"$title\"") },
                onFailure = { e -> _events.tryEmit(e.localizedMessage ?: "Failed to remove movie.") }
            )
        }
    }
}
