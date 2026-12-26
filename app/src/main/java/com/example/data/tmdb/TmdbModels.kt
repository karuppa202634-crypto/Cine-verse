package com.example.data.tmdb

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class LanguageFilter(
    val code: String?,
    val displayName: String,
    val nativeLabel: String
) {
    ALL(null, "All", "All"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    TELUGU("te", "Telugu", "తెలుగు"),
    MALAYALAM("ml", "Malayalam", "മലയാളം"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    HINDI("hi", "Hindi", "हिन्दी"),
    ENGLISH("en", "English", "EN"),
    KOREAN("ko", "Korean", "한국어"),
    JAPANESE("ja", "Japanese", "日本語"),
    FRENCH("fr", "French", "FR"),
    SPANISH("es", "Spanish", "ES"),
    OTHER("intl", "World", "Other");

    companion object {
        fun labelForCode(code: String): String {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.displayName
                ?: code.uppercase()
        }
    }
}

@JsonClass(generateAdapter = true)
data class TmdbPagedResponse<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @Json(name = "total_pages") val totalPages: Int = 1,
    @Json(name = "total_results") val totalResults: Int = 0
)

@JsonClass(generateAdapter = true)
data class TmdbMovieDto(
    val id: Int,
    val title: String = "",
    @Json(name = "original_title") val originalTitle: String = "",
    val overview: String = "",
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "original_language") val originalLanguage: String = "en",
    @Json(name = "vote_average") val voteAverage: Double = 0.0,
    @Json(name = "vote_count") val voteCount: Int = 0,
    @Json(name = "genre_ids") val genreIds: List<Int> = emptyList(),
    val popularity: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class TmdbGenreDto(
    val id: Int,
    val name: String
)

@JsonClass(generateAdapter = true)
data class TmdbGenreListResponse(
    val genres: List<TmdbGenreDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbMovieDetailDto(
    val id: Int,
    val title: String = "",
    val tagline: String? = null,
    val overview: String = "",
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "original_language") val originalLanguage: String = "en",
    @Json(name = "vote_average") val voteAverage: Double = 0.0,
    @Json(name = "vote_count") val voteCount: Int = 0,
    val runtime: Int? = null,
    @Json(name = "imdb_id") val imdbId: String? = null,
    val status: String? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    val credits: TmdbCreditsDto? = null,
    val videos: TmdbVideosResponseDto? = null,
    @Json(name = "release_dates") val releaseDates: TmdbReleaseDatesResponseDto? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbCastDto(
    val id: Int,
    val name: String = "",
    val character: String? = null,
    @Json(name = "profile_path") val profilePath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCrewDto(
    val id: Int,
    val name: String = "",
    val job: String? = null,
    val department: String? = null,
    @Json(name = "profile_path") val profilePath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbVideosResponseDto(
    val results: List<TmdbVideoDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbVideoDto(
    val id: String = "",
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TmdbReleaseDatesResponseDto(
    val results: List<TmdbReleaseDateCountryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbReleaseDateCountryDto(
    @Json(name = "iso_3166_1") val countryCode: String = "",
    @Json(name = "release_dates") val releaseDates: List<TmdbReleaseDateEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbReleaseDateEntryDto(
    val certification: String = ""
)

@JsonClass(generateAdapter = true)
data class TmdbPersonDto(
    val id: Int,
    val name: String = "",
    @Json(name = "known_for_department") val knownForDepartment: String? = null,
    @Json(name = "profile_path") val profilePath: String? = null,
    @Json(name = "known_for") val knownFor: List<TmdbKnownForDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbKnownForDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbPersonMovieCreditsDto(
    val cast: List<TmdbMovieDto> = emptyList(),
    val crew: List<TmdbMovieDto> = emptyList()
)

// Clean UI domain models
data class MovieSummary(
    val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String,
    val originalLanguage: String,
    val voteAverage: Double,
    val genreNames: List<String>
) {
    val posterUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w1280$it" }

    val languageLabel: String
        get() = LanguageFilter.labelForCode(originalLanguage)

    val releaseYear: String
        get() = releaseDate.take(4)

    val genreSummary: String
        get() = genreNames.take(3).joinToString(" • ")
}

data class CastMember(
    val id: Int,
    val name: String,
    val role: String,
    val profileUrl: String?
)

data class PersonSummary(
    val id: Int,
    val name: String,
    val department: String,
    val profileUrl: String?,
    val knownForTitles: String
)

data class MovieDetail(
    val id: Int,
    val title: String,
    val tagline: String?,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String,
    val originalLanguage: String,
    val voteAverage: Double,
    val voteCount: Int,
    val runtimeMinutes: Int?,
    val imdbId: String?,
    val status: String?,
    val genres: List<String>,
    val directors: List<String>,
    val cast: List<CastMember>,
    val keyCrew: List<CastMember>,
    val trailerUrl: String?,
    val trailerTitle: String?,
    val ageCertification: String?
) {
    val posterUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w1280$it" }

    val imdbUrl: String?
        get() = imdbId?.takeIf { it.startsWith("tt") }?.let { "https://www.imdb.com/title/$it/" }

    val languageLabel: String
        get() = LanguageFilter.labelForCode(originalLanguage)

    fun toSummary(): MovieSummary = MovieSummary(
        id = id,
        title = title,
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate,
        originalLanguage = originalLanguage,
        voteAverage = voteAverage,
        genreNames = genres
    )
}

sealed interface TmdbResult<out T> {
    data class Success<T>(val data: T) : TmdbResult<T>
    data object MissingApiKey : TmdbResult<Nothing>
    data class Error(val message: String) : TmdbResult<Nothing>
}
