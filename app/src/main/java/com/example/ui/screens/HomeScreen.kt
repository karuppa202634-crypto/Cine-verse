package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.tmdb.LanguageFilter
import com.example.data.tmdb.MovieSummary
import com.example.ui.components.CinemaErrorState
import com.example.ui.components.MoviePosterCard
import com.example.ui.components.TmdbSetupBanner
import com.example.ui.state.HomeUiState
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverText
import java.util.Locale

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    selectedLanguage: LanguageFilter,
    onSelectLanguage: (LanguageFilter) -> Unit,
    onMovieClick: (Int) -> Unit,
    onAskAiForMovie: (MovieSummary) -> Unit,
    onOpenAiTab: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item(key = "top_brand_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CinemaRed)
                    )
                    Text(
                        text = stringResource(R.string.auth_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = IvoryText
                    )
                }
                Surface(
                    onClick = onOpenAiTab,
                    shape = RoundedCornerShape(50),
                    color = CinemaRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CinemaRed.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("home_header_ai_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Gemini",
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryText
                        )
                    }
                }
            }
        }

        item(key = "language_bar") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LanguageFilter.entries, key = { it.name }) { lang ->
                    val selected = lang == selectedLanguage
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLanguage(lang) },
                        label = {
                            Text(
                                text = if (lang == LanguageFilter.ALL) "All Cinema" else lang.displayName,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaRed,
                            selectedLabelColor = IvoryText,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = SilverText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = CinemaRed
                        ),
                        modifier = Modifier.testTag("home_lang_${lang.name.lowercase()}")
                    )
                }
            }
        }

        when (homeState) {
            HomeUiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CinemaRed)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Loading ${selectedLanguage.displayName} cinema…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverText
                            )
                        }
                    }
                }
            }

            HomeUiState.MissingApiKey -> {
                item(key = "missing_key") {
                    TmdbSetupBanner(
                        onOpenAiClick = onOpenAiTab,
                        onRetryClick = onRetry,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }

            is HomeUiState.Error -> {
                item(key = "error") {
                    CinemaErrorState(
                        message = homeState.message,
                        onRetry = onRetry,
                        modifier = Modifier.padding(top = 48.dp)
                    )
                }
            }

            is HomeUiState.Success -> {
                val feed = homeState.feed
                if (feed.featured.isNotEmpty()) {
                    item(key = "hero_pager") {
                        Spacer(modifier = Modifier.height(10.dp))
                        FeaturedBannerCarousel(
                            movies = feed.featured,
                            onDetailsClick = { onMovieClick(it.id) },
                            onAskAiClick = onAskAiForMovie
                        )
                    }
                }

                if (feed.trending.isNotEmpty()) {
                    item(key = "section_trending") {
                        MovieSectionRow(
                            title = stringResource(R.string.home_trending),
                            movies = feed.trending,
                            onMovieClick = { onMovieClick(it.id) }
                        )
                    }
                }

                if (feed.latest.isNotEmpty()) {
                    item(key = "section_latest") {
                        MovieSectionRow(
                            title = stringResource(R.string.home_latest),
                            movies = feed.latest,
                            onMovieClick = { onMovieClick(it.id) }
                        )
                    }
                }

                if (feed.popular.isNotEmpty()) {
                    item(key = "section_popular") {
                        MovieSectionRow(
                            title = stringResource(R.string.home_popular),
                            movies = feed.popular,
                            onMovieClick = { onMovieClick(it.id) }
                        )
                    }
                }

                if (feed.upcoming.isNotEmpty()) {
                    item(key = "section_upcoming") {
                        MovieSectionRow(
                            title = stringResource(R.string.home_upcoming),
                            movies = feed.upcoming,
                            onMovieClick = { onMovieClick(it.id) }
                        )
                    }
                }

                if (feed.trending.isEmpty() && feed.latest.isEmpty() && feed.popular.isEmpty() && feed.upcoming.isEmpty()) {
                    item(key = "empty_feed") {
                        CinemaErrorState(
                            message = "No movies returned for ${selectedLanguage.displayName} right now.",
                            onRetry = onRetry,
                            modifier = Modifier.padding(top = 36.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedBannerCarousel(
    movies: List<MovieSummary>,
    onDetailsClick: (MovieSummary) -> Unit,
    onAskAiClick: (MovieSummary) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { movies.size })

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val movie = movies[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(272.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                AsyncImage(
                    model = movie.backdropUrl ?: movie.posterUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ObsidianBlack.copy(alpha = 0.50f),
                                    ObsidianBlack.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CinemaRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_featured),
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = movie.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = IvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (movie.voteAverage > 0.0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", movie.voteAverage),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IvoryText
                                )
                            }
                        }
                        val meta = listOfNotNull(
                            movie.releaseYear.takeIf { it.isNotBlank() },
                            movie.languageLabel,
                            movie.genreNames.firstOrNull()
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = SilverText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onDetailsClick(movie) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaRed),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_details_${movie.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.home_view_details))
                        }
                        OutlinedButton(
                            onClick = { onAskAiClick(movie) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_ask_ai_${movie.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.home_ask_ai),
                                color = IvoryText
                            )
                        }
                    }
                }
            }
        }

        if (movies.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(movies.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(5.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) CinemaRed else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieSectionRow(
    title: String,
    movies: List<MovieSummary>,
    onMovieClick: (MovieSummary) -> Unit
) {
    Column(modifier = Modifier.padding(top = 24.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CinemaRed)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(movies, key = { "${title}_${it.id}" }) { movie ->
                MoviePosterCard(
                    movie = movie,
                    onClick = { onMovieClick(movie) }
                )
            }
        }
    }
}
