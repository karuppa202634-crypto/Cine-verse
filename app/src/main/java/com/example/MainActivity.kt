package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.firebase.ChatRepository
import com.example.data.firebase.WatchlistRepository
import com.example.ui.components.CinemaBottomBar
import com.example.ui.components.CinemaNavigationRail
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CinemaAiScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MovieDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.state.AppTab
import com.example.ui.state.WatchlistUiState
import com.example.ui.theme.CinemaAiTheme
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.CinemaAiViewModel
import com.example.ui.viewmodel.MoviesViewModel
import com.example.ui.viewmodel.WatchlistViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            CinemaAiTheme {
                CinemaAiRoot()
            }
        }
    }
}

@Composable
private fun CinemaAiRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            CinemaAiApp(
                currentUserId = uid,
                userEmail = currentUser?.email
            )
        }
    }
}

@Composable
private fun CinemaAiApp(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val moviesViewModel: MoviesViewModel = viewModel(
        key = "movies_$currentUserId",
        factory = viewModelFactory {
            initializer { MoviesViewModel() }
        }
    )

    val watchlistViewModel: WatchlistViewModel = viewModel(
        key = "watchlist_$currentUserId",
        factory = viewModelFactory {
            initializer { WatchlistViewModel(WatchlistRepository(context.applicationContext)) }
        }
    )

    val cinemaAiViewModel: CinemaAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { CinemaAiViewModel(ChatRepository(context.applicationContext)) }
        }
    )

    LaunchedEffect(watchlistViewModel) {
        watchlistViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var activeMovieId by rememberSaveable { mutableStateOf<Int?>(null) }

    val homeState by moviesViewModel.homeState.collectAsStateWithLifecycle()
    val selectedHomeLanguage by moviesViewModel.selectedHomeLanguage.collectAsStateWithLifecycle()
    val searchState by moviesViewModel.searchState.collectAsStateWithLifecycle()
    val detailState by moviesViewModel.detailState.collectAsStateWithLifecycle()
    val watchlistState by watchlistViewModel.uiState.collectAsStateWithLifecycle()
    val aiState by cinemaAiViewModel.uiState.collectAsStateWithLifecycle()

    val openMovie: (Int) -> Unit = { movieId ->
        activeMovieId = movieId
        moviesViewModel.loadMovieDetail(movieId)
    }

    val closeMovie: () -> Unit = {
        activeMovieId = null
        moviesViewModel.clearMovieDetail()
    }

    val askAiPrompt: (String) -> Unit = { prompt ->
        closeMovie()
        selectedTab = AppTab.AI
        cinemaAiViewModel.sendMessage(prompt)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Color(0xFF1F1F2B),
                        contentColor = IvoryText,
                        actionColor = CinemaRed
                    )
                }
            },
            bottomBar = {
                if (!useRail && activeMovieId == null) {
                    CinemaBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (activeMovieId == null) innerPadding.calculateBottomPadding() else 0.dp)
            ) {
                if (useRail) {
                    CinemaNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = {
                            if (activeMovieId != null) closeMovie()
                            selectedTab = it
                        }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (activeMovieId != null) {
                        val savedItem = (watchlistState as? WatchlistUiState.Success)
                            ?.items
                            ?.firstOrNull { it.tmdbId.toInt() == activeMovieId }

                        MovieDetailScreen(
                            detailState = detailState,
                            savedItem = savedItem,
                            onBack = closeMovie,
                            onRetry = { activeMovieId?.let { moviesViewModel.loadMovieDetail(it) } },
                            onToggleWatchLater = { watchlistViewModel.toggleWatchLater(it) },
                            onToggleFavorite = { watchlistViewModel.toggleFavorite(it) },
                            onAskAi = { detail ->
                                val year = detail.releaseDate.take(4).ifBlank { "" }
                                val dir = detail.directors.firstOrNull()?.let { " directed by $it" }.orEmpty()
                                askAiPrompt(
                                    "Tell me about the movie \"${detail.title}\"${if (year.isNotBlank()) " ($year)" else ""}$dir — its themes, vibe, and why people love it, strictly WITHOUT spoilers."
                                )
                            },
                            onOpenAiTab = {
                                closeMovie()
                                selectedTab = AppTab.AI
                            }
                        )
                    } else {
                        Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    homeState = homeState,
                                    selectedLanguage = selectedHomeLanguage,
                                    onSelectLanguage = { moviesViewModel.selectHomeLanguage(it) },
                                    onMovieClick = openMovie,
                                    onAskAiForMovie = { movie ->
                                        askAiPrompt(
                                            "Give me a spoiler-free overview and recommendation note for \"${movie.title}\" (${movie.releaseYear}, ${movie.languageLabel})."
                                        )
                                    },
                                    onOpenAiTab = { selectedTab = AppTab.AI },
                                    onRetry = { moviesViewModel.retryHome() }
                                )

                                AppTab.SEARCH -> SearchScreen(
                                    state = searchState,
                                    onQueryChange = { moviesViewModel.onSearchQueryChanged(it) },
                                    onModeChange = { moviesViewModel.onSearchModeChanged(it) },
                                    onLanguageChange = { moviesViewModel.onSearchLanguageChanged(it) },
                                    onGenreToggle = { moviesViewModel.onSearchGenreChanged(it) },
                                    onMovieClick = openMovie,
                                    onPersonClick = { moviesViewModel.openPersonCredits(it) },
                                    onClosePerson = { moviesViewModel.closePersonCredits() },
                                    onOpenAiTab = { selectedTab = AppTab.AI },
                                    onRetry = { moviesViewModel.retrySearch() }
                                )

                                AppTab.WATCHLIST -> WatchlistScreen(
                                    uiState = watchlistState,
                                    userEmail = userEmail,
                                    onMovieClick = openMovie,
                                    onToggleFavorite = { watchlistViewModel.toggleFavorite(it) },
                                    onRemove = { id, title -> watchlistViewModel.removeMovie(id, title) },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )

                                AppTab.AI -> CinemaAiScreen(
                                    state = aiState,
                                    onSendMessage = { cinemaAiViewModel.sendMessage(it) },
                                    onRetry = { cinemaAiViewModel.retryLastMessage() },
                                    onClearChat = { cinemaAiViewModel.clearChat() },
                                    onDismissError = { cinemaAiViewModel.dismissError() },
                                    onCopiedNotice = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
