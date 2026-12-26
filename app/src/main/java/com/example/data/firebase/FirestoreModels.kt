package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.tmdb.MovieSummary
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WatchlistCategory {
    WATCH_LATER,
    FAVORITE,
    BOTH;

    companion object {
        fun fromRaw(raw: String): WatchlistCategory =
            entries.firstOrNull { it.name == raw } ?: WATCH_LATER
    }
}

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tmdbId: Long = 0L,
    val title: String = "",
    val posterPath: String = "",
    val backdropPath: String = "",
    val releaseDate: String = "",
    val originalLanguage: String = "en",
    val voteAverage: Double = 0.0,
    val genreSummary: String = "",
    val listCategory: String = WatchlistCategory.WATCH_LATER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: WatchlistCategory
        get() = WatchlistCategory.fromRaw(listCategory)

    val inWatchLater: Boolean
        get() = categoryEnum == WatchlistCategory.WATCH_LATER || categoryEnum == WatchlistCategory.BOTH

    val inFavorites: Boolean
        get() = categoryEnum == WatchlistCategory.FAVORITE || categoryEnum == WatchlistCategory.BOTH

    fun toMovieSummary(): MovieSummary = MovieSummary(
        id = tmdbId.toInt(),
        title = title,
        overview = "",
        posterPath = posterPath.ifBlank { null },
        backdropPath = backdropPath.ifBlank { null },
        releaseDate = releaseDate,
        originalLanguage = originalLanguage,
        voteAverage = voteAverage,
        genreNames = genreSummary.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val sequence: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fromUser: Boolean
        get() = role == "user"
}
