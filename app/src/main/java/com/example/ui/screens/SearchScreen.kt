package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.tmdb.LanguageFilter
import com.example.data.tmdb.PersonSummary
import com.example.ui.components.CinemaErrorState
import com.example.ui.components.MoviePosterCard
import com.example.ui.components.TmdbSetupBanner
import com.example.ui.state.SearchContentState
import com.example.ui.state.SearchMode
import com.example.ui.state.SearchUiState
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverText

@Composable
fun SearchScreen(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onModeChange: (SearchMode) -> Unit,
    onLanguageChange: (LanguageFilter) -> Unit,
    onGenreToggle: (Int?) -> Unit,
    onMovieClick: (Int) -> Unit,
    onPersonClick: (PersonSummary) -> Unit,
    onClosePerson: () -> Unit,
    onOpenAiTab: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.selectedPerson != null) {
        BackHandler { onClosePerson() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .testTag("search_screen")
    ) {
        if (state.selectedPerson != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClosePerson,
                    modifier = Modifier.testTag("person_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to search",
                        tint = IvoryText
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.selectedPerson.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.selectedPerson.department,
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaRed
                    )
                }
            }

            if (state.isLoadingPersonMovies) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaRed)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.personMovies, key = { it.id }) { movie ->
                        MoviePosterCard(
                            movie = movie,
                            onClick = { onMovieClick(movie.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            return@Column
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "DISCOVER & SEARCH",
                style = MaterialTheme.typography.displayMedium,
                color = IvoryText
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_hint),
                        color = MutedText
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = CinemaRed
                    )
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = SilverText
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = CinemaRed,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    cursorColor = CinemaRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
        }

        // Mode chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchMode.entries, key = { it.name }) { mode ->
                val selected = state.mode == mode
                FilterChip(
                    selected = selected,
                    onClick = { onModeChange(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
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
                    modifier = Modifier.testTag("search_mode_${mode.name.lowercase()}")
                )
            }
        }

        // Language chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LanguageFilter.entries, key = { "sl_${it.name}" }) { lang ->
                val selected = state.selectedLanguage == lang
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = IvoryText,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        labelColor = SilverText
                    ),
                    modifier = Modifier.testTag("search_lang_${lang.name.lowercase()}")
                )
            }
        }

        // Genre chips
        if (state.genres.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.genres, key = { "sg_${it.id}" }) { genre ->
                    val selected = state.selectedGenreId == genre.id
                    FilterChip(
                        selected = selected,
                        onClick = { onGenreToggle(genre.id) },
                        label = { Text(genre.name, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MutedText
                        ),
                        modifier = Modifier.testTag("search_genre_${genre.id}")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (val content = state.content) {
            SearchContentState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaRed)
                }
            }

            SearchContentState.MissingApiKey -> {
                TmdbSetupBanner(
                    onOpenAiClick = onOpenAiTab,
                    onRetryClick = onRetry,
                    modifier = Modifier.padding(16.dp)
                )
            }

            is SearchContentState.Error -> {
                CinemaErrorState(
                    message = content.message,
                    onRetry = onRetry,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }

            is SearchContentState.Success -> {
                val showPeople = state.mode != SearchMode.MOVIES && content.people.isNotEmpty()
                val showMovies = state.mode != SearchMode.PEOPLE

                if (!showPeople && (!showMovies || content.movies.isEmpty())) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_no_results),
                            style = MaterialTheme.typography.bodyLarge,
                            color = SilverText
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showPeople) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "people_section") {
                                Column {
                                    Text(
                                        text = "Actors & Directors",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = IvoryText
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(content.people, key = { "person_${it.id}" }) { person ->
                                            PersonChipCard(
                                                person = person,
                                                onClick = { onPersonClick(person) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(18.dp))
                                    if (showMovies && content.movies.isNotEmpty()) {
                                        Text(
                                            text = "Movies",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = IvoryText
                                        )
                                    }
                                }
                            }
                        }

                        if (showMovies) {
                            items(content.movies, key = { "sm_${it.id}" }) { movie ->
                                MoviePosterCard(
                                    movie = movie,
                                    onClick = { onMovieClick(movie.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonChipCard(
    person: PersonSummary,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(196.dp)
            .clickable(onClick = onClick)
            .testTag("person_card_${person.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (person.profileUrl != null) {
                    AsyncImage(
                        model = person.profileUrl,
                        contentDescription = person.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = SilverText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = person.department,
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaRed,
                    maxLines = 1
                )
                if (person.knownForTitles.isNotBlank()) {
                    Text(
                        text = person.knownForTitles,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
