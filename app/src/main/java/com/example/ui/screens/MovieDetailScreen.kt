package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.WatchlistItem
import com.example.data.tmdb.CastMember
import com.example.data.tmdb.MovieDetail
import com.example.data.tmdb.MovieSummary
import com.example.ui.components.CinemaErrorState
import com.example.ui.components.TmdbSetupBanner
import com.example.ui.state.MovieDetailUiState
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverText
import java.util.Locale

@Composable
fun MovieDetailScreen(
    detailState: MovieDetailUiState,
    savedItem: WatchlistItem?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleWatchLater: (MovieSummary) -> Unit,
    onToggleFavorite: (MovieSummary) -> Unit,
    onAskAi: (MovieDetail) -> Unit,
    onOpenAiTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("movie_detail_screen")
    ) {
        when (detailState) {
            MovieDetailUiState.Idle,
            MovieDetailUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaRed)
                }
            }

            MovieDetailUiState.MissingApiKey -> {
                TmdbSetupBanner(
                    onOpenAiClick = onOpenAiTab,
                    onRetryClick = onRetry,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp)
                )
            }

            is MovieDetailUiState.Error -> {
                CinemaErrorState(
                    message = detailState.message,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is MovieDetailUiState.Success -> {
                MovieDetailContent(
                    detail = detailState.detail,
                    savedItem = savedItem,
                    onToggleWatchLater = { onToggleWatchLater(detailState.detail.toSummary()) },
                    onToggleFavorite = { onToggleFavorite(detailState.detail.toSummary()) },
                    onAskAi = { onAskAi(detailState.detail) }
                )
            }
        }

        // Top floating back button
        Surface(
            shape = CircleShape,
            color = ObsidianBlack.copy(alpha = 0.65f),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier
                .statusBarsPadding()
                .padding(14.dp)
                .align(Alignment.TopStart)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate back",
                    tint = IvoryText
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovieDetailContent(
    detail: MovieDetail,
    savedItem: WatchlistItem?,
    onToggleWatchLater: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAskAi: () -> Unit
) {
    val context = LocalContext.current
    val inWatchLater = savedItem?.inWatchLater == true
    val inFavorites = savedItem?.inFavorites == true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item(key = "backdrop_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                AsyncImage(
                    model = detail.backdropUrl ?: detail.posterUrl,
                    contentDescription = detail.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    ObsidianBlack
                                )
                            )
                        )
                )
            }
        }

        item(key = "primary_info") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                AsyncImage(
                    model = detail.posterUrl,
                    contentDescription = detail.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(114.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = IvoryText
                    )
                    detail.tagline?.let { tag ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"$tag\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (detail.voteAverage > 0.0) {
                            MetaBadge(
                                label = "★ ${String.format(Locale.US, "%.1f", detail.voteAverage)} / 10",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = GoldAccent
                            )
                        }
                        detail.ageCertification?.let { cert ->
                            MetaBadge(
                                label = cert,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = IvoryText
                            )
                        }
                        MetaBadge(
                            label = detail.languageLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = IvoryText
                        )
                        detail.runtimeMinutes?.let { mins ->
                            val hours = mins / 60
                            val rem = mins % 60
                            val text = if (hours > 0) "${hours}h ${rem}m" else "${rem}m"
                            MetaBadge(
                                label = text,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = SilverText
                            )
                        }
                    }
                    if (detail.releaseDate.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Release: ${detail.releaseDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                    }
                }
            }
        }

        item(key = "actions") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        detail.trailerUrl?.let { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    },
                    enabled = detail.trailerUrl != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("detail_trailer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (detail.trailerUrl != null) {
                            stringResource(R.string.detail_trailer)
                        } else {
                            stringResource(R.string.detail_no_trailer)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleWatchLater,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (inWatchLater) CinemaRed else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_watch_later_button")
                    ) {
                        Icon(
                            imageVector = if (inWatchLater) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = if (inWatchLater) CinemaRed else IvoryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (inWatchLater) stringResource(R.string.detail_saved)
                            else stringResource(R.string.detail_watch_later),
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onToggleFavorite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (inFavorites) CinemaRed else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (inFavorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (inFavorites) CinemaRed else IvoryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (inFavorites) stringResource(R.string.detail_favorited)
                            else stringResource(R.string.detail_favorite),
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAskAi,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_ask_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.detail_ask_ai),
                            maxLines = 1
                        )
                    }

                    detail.imdbUrl?.let { imdbUrl ->
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(imdbUrl)))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_imdb_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("IMDb", color = GoldAccent)
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.detail_spoiler_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText
                )
            }
        }

        if (detail.genres.isNotEmpty()) {
            item(key = "genres") {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    detail.genres.forEach { genre ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelMedium,
                                color = SilverText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "overview") {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.detail_story),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = detail.overview,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SilverText
                )

                if (detail.directors.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.detail_director)}:",
                            style = MaterialTheme.typography.labelLarge,
                            color = CinemaRed
                        )
                        Text(
                            text = detail.directors.joinToString(", "),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = IvoryText
                        )
                    }
                }
            }
        }

        if (detail.cast.isNotEmpty()) {
            item(key = "cast_section") {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = stringResource(R.string.detail_cast),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(detail.cast, key = { "cast_${it.id}_${it.role}" }) { member ->
                            CastCard(member = member)
                        }
                    }
                }
            }
        }

        if (detail.keyCrew.isNotEmpty()) {
            item(key = "crew_section") {
                Column(modifier = Modifier.padding(top = 22.dp)) {
                    Text(
                        text = "Key Crew",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(detail.keyCrew, key = { "crew_${it.id}_${it.role}" }) { member ->
                            CastCard(member = member)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaBadge(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CastCard(member: CastMember) {
    Column(
        modifier = Modifier.width(88.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            if (member.profileUrl != null) {
                AsyncImage(
                    model = member.profileUrl,
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = MutedText,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = member.name,
            style = MaterialTheme.typography.labelMedium,
            color = IvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = member.role,
            style = MaterialTheme.typography.bodySmall,
            color = MutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
