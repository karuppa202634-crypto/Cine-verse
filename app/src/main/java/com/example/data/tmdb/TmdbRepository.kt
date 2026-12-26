package com.example.data.tmdb

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class HomeFeedData(
    val featured: List<MovieSummary>,
    val trending: List<MovieSummary>,
    val latest: List<MovieSummary>,
    val popular: List<MovieSummary>,
    val upcoming: List<MovieSummary>,
    val genres: List<TmdbGenreDto>
)

data class SearchResultsData(
    val movies: List<MovieSummary>,
    val people: List<PersonSummary>
)

class TmdbRepository(
    private val api: TmdbApiService = TmdbClient.api
) {
    private var genreCache: Map<Int, String> = emptyMap()
    private var genreListCache: List<TmdbGenreDto> = emptyList()

    val isConfigured: Boolean
        get() = TmdbClient.isConfigured

    private suspend fun ensureGenres(): Map<Int, String> {
        if (genreCache.isNotEmpty()) return genreCache
        val response = api.getMovieGenres()
        genreListCache = response.genres
        genreCache = response.genres.associate { it.id to it.name }
        return genreCache
    }

    suspend fun loadGenres(): TmdbResult<List<TmdbGenreDto>> = executeTmdbCall {
        ensureGenres()
        genreListCache
    }

    suspend fun loadHomeFeed(language: LanguageFilter): TmdbResult<HomeFeedData> = executeTmdbCall {
        val genreMap = ensureGenres()
        val todayStr = dateOffsetString(0)
        val sixtyDaysAgoStr = dateOffsetString(-60)
        val tomorrowStr = dateOffsetString(1)

        coroutineScope {
            if (language == LanguageFilter.ALL) {
                val trendingDeferred = async { api.getTrendingMovies() }
                val latestDeferred = async { api.getNowPlayingMovies() }
                val popularDeferred = async { api.getPopularMovies() }
                val upcomingDeferred = async { api.getUpcomingMovies() }

                val trending = trendingDeferred.await().results.map { it.toSummary(genreMap) }
                val latest = latestDeferred.await().results.map { it.toSummary(genreMap) }
                val popular = popularDeferred.await().results.map { it.toSummary(genreMap) }
                val upcoming = upcomingDeferred.await().results.map { it.toSummary(genreMap) }
                val featured = trending.filter { !it.backdropPath.isNullOrBlank() }.take(6)
                    .ifEmpty { popular.take(5) }

                HomeFeedData(
                    featured = featured,
                    trending = trending,
                    latest = latest,
                    popular = popular,
                    upcoming = upcoming,
                    genres = genreListCache
                )
            } else {
                val langCode = if (language == LanguageFilter.OTHER) null else language.code
                val excludeCodes = if (language == LanguageFilter.OTHER) {
                    "en|ta|te|ml|kn|hi|ko|ja|fr|es"
                } else null

                val trendingDeferred = async {
                    api.discoverMovies(
                        language = langCode,
                        excludeLanguages = excludeCodes,
                        sortBy = "popularity.desc",
                        releaseDateGte = dateOffsetString(-365),
                        releaseDateLte = todayStr
                    )
                }
                val latestDeferred = async {
                    api.discoverMovies(
                        language = langCode,
                        excludeLanguages = excludeCodes,
                        sortBy = "primary_release_date.desc",
                        releaseDateGte = sixtyDaysAgoStr,
                        releaseDateLte = todayStr
                    )
                }
                val popularDeferred = async {
                    api.discoverMovies(
                        language = langCode,
                        excludeLanguages = excludeCodes,
                        sortBy = "vote_average.desc",
                        voteCountGte = if (language == LanguageFilter.TAMIL || language == LanguageFilter.MALAYALAM || language == LanguageFilter.KANNADA) 25 else 100
                    )
                }
                val upcomingDeferred = async {
                    api.discoverMovies(
                        language = langCode,
                        excludeLanguages = excludeCodes,
                        sortBy = "primary_release_date.asc",
                        releaseDateGte = tomorrowStr
                    )
                }

                val trending = trendingDeferred.await().results.map { it.toSummary(genreMap) }
                val latest = latestDeferred.await().results.map { it.toSummary(genreMap) }
                val popular = popularDeferred.await().results.map { it.toSummary(genreMap) }
                val upcoming = upcomingDeferred.await().results.map { it.toSummary(genreMap) }
                val featured = trending.filter { !it.backdropPath.isNullOrBlank() }.take(5)
                    .ifEmpty { popular.filter { !it.backdropPath.isNullOrBlank() }.take(5) }
                    .ifEmpty { trending.take(5) }

                HomeFeedData(
                    featured = featured,
                    trending = trending,
                    latest = latest,
                    popular = popular,
                    upcoming = upcoming,
                    genres = genreListCache
                )
            }
        }
    }

    suspend fun getMovieDetail(movieId: Int): TmdbResult<MovieDetail> = executeTmdbCall {
        val dto = api.getMovieDetail(movieId)
        val directors = dto.credits?.crew
            ?.filter { it.job.equals("Director", ignoreCase = true) }
            ?.map { it.name }
            ?.distinct()
            .orEmpty()

        val cast = dto.credits?.cast
            ?.take(20)
            ?.map {
                CastMember(
                    id = it.id,
                    name = it.name,
                    role = it.character.orEmpty().ifBlank { "Cast" },
                    profileUrl = it.profilePath?.takeIf { p -> p.isNotBlank() }
                        ?.let { p -> "https://image.tmdb.org/t/p/w185$p" }
                )
            }
            .orEmpty()

        val keyCrewJobs = setOf("Director", "Writer", "Screenplay", "Story", "Original Music Composer", "Director of Photography", "Producer")
        val keyCrew = dto.credits?.crew
            ?.filter { it.job in keyCrewJobs }
            ?.distinctBy { "${it.id}_${it.job}" }
            ?.take(12)
            ?.map {
                CastMember(
                    id = it.id,
                    name = it.name,
                    role = it.job.orEmpty(),
                    profileUrl = it.profilePath?.takeIf { p -> p.isNotBlank() }
                        ?.let { p -> "https://image.tmdb.org/t/p/w185$p" }
                )
            }
            .orEmpty()

        val videos = dto.videos?.results.orEmpty()
            .filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
        val chosenVideo = videos.firstOrNull { it.official && it.type.equals("Trailer", true) }
            ?: videos.firstOrNull { it.type.equals("Trailer", true) }
            ?: videos.firstOrNull { it.official && it.type.equals("Teaser", true) }
            ?: videos.firstOrNull { it.type.equals("Teaser", true) }

        val certPriority = listOf("IN", "US", "GB", "CA")
        val releaseCountries = dto.releaseDates?.results.orEmpty()
        val certification = certPriority.firstNotNullOfOrNull { code ->
            releaseCountries.firstOrNull { it.countryCode.equals(code, true) }
                ?.releaseDates
                ?.firstOrNull { it.certification.isNotBlank() }
                ?.certification
        } ?: releaseCountries.firstNotNullOfOrNull { c ->
            c.releaseDates.firstOrNull { it.certification.isNotBlank() }?.certification
        }

        MovieDetail(
            id = dto.id,
            title = dto.title.ifBlank { dto.id.toString() },
            tagline = dto.tagline?.takeIf { it.isNotBlank() },
            overview = dto.overview.ifBlank { "No overview available yet." },
            posterPath = dto.posterPath,
            backdropPath = dto.backdropPath,
            releaseDate = dto.releaseDate.orEmpty(),
            originalLanguage = dto.originalLanguage,
            voteAverage = dto.voteAverage,
            voteCount = dto.voteCount,
            runtimeMinutes = dto.runtime?.takeIf { it > 0 },
            imdbId = dto.imdbId,
            status = dto.status,
            genres = dto.genres.map { it.name },
            directors = directors,
            cast = cast,
            keyCrew = keyCrew,
            trailerUrl = chosenVideo?.let { "https://www.youtube.com/watch?v=${it.key}" },
            trailerTitle = chosenVideo?.name,
            ageCertification = certification?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun search(
        query: String,
        language: LanguageFilter,
        genreId: Int?
    ): TmdbResult<SearchResultsData> = executeTmdbCall {
        val genreMap = ensureGenres()
        val trimmed = query.trim()
        coroutineScope {
            if (trimmed.isNotEmpty()) {
                val moviesDeferred = async { api.searchMovies(query = trimmed) }
                val peopleDeferred = async { api.searchPeople(query = trimmed) }

                val rawMovies = moviesDeferred.await().results
                val filteredMovies = rawMovies.filter { dto ->
                    val langMatches = when (language) {
                        LanguageFilter.ALL -> true
                        LanguageFilter.OTHER -> dto.originalLanguage !in setOf("en", "ta", "te", "ml", "kn", "hi", "ko", "ja", "fr", "es")
                        else -> dto.originalLanguage.equals(language.code, ignoreCase = true)
                    }
                    val genreMatches = genreId == null || dto.genreIds.contains(genreId)
                    langMatches && genreMatches
                }.map { it.toSummary(genreMap) }

                val people = peopleDeferred.await().results.take(15).map { person ->
                    PersonSummary(
                        id = person.id,
                        name = person.name,
                        department = person.knownForDepartment.orEmpty().ifBlank { "Cinema" },
                        profileUrl = person.profilePath?.takeIf { it.isNotBlank() }
                            ?.let { "https://image.tmdb.org/t/p/w185$it" },
                        knownForTitles = person.knownFor.mapNotNull { it.title ?: it.name }.take(3).joinToString(" • ")
                    )
                }

                SearchResultsData(movies = filteredMovies, people = people)
            } else {
                val langCode = if (language == LanguageFilter.ALL || language == LanguageFilter.OTHER) null else language.code
                val excludeCodes = if (language == LanguageFilter.OTHER) "en|ta|te|ml|kn|hi|ko|ja|fr|es" else null
                val movies = api.discoverMovies(
                    language = langCode,
                    excludeLanguages = excludeCodes,
                    genres = genreId?.toString(),
                    sortBy = "popularity.desc"
                ).results.map { it.toSummary(genreMap) }
                SearchResultsData(movies = movies, people = emptyList())
            }
        }
    }

    suspend fun getPersonMovies(personId: Int): TmdbResult<List<MovieSummary>> = executeTmdbCall {
        val genreMap = ensureGenres()
        val credits = api.getPersonMovieCredits(personId)
        (credits.cast + credits.crew)
            .distinctBy { it.id }
            .sortedByDescending { it.popularity }
            .take(30)
            .map { it.toSummary(genreMap) }
    }

    private suspend fun <T> executeTmdbCall(block: suspend () -> T): TmdbResult<T> {
        if (!TmdbClient.isConfigured) {
            return TmdbResult.MissingApiKey
        }
        return withContext(Dispatchers.IO) {
            try {
                TmdbResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val message = when (e.code()) {
                    401 -> "Invalid TMDB API key. Please check TMDB_API_KEY in the AI Studio Secrets panel."
                    404 -> "Movie information not found on TMDB."
                    429 -> "TMDB rate limit reached. Please wait a moment and retry."
                    else -> "TMDB request failed (HTTP ${e.code()})."
                }
                TmdbResult.Error(message)
            } catch (e: IOException) {
                TmdbResult.Error("Network connection unavailable. Check your internet and try again.")
            } catch (e: Exception) {
                TmdbResult.Error(e.localizedMessage ?: "Failed to load movie data from TMDB.")
            }
        }
    }

    private fun TmdbMovieDto.toSummary(genreMap: Map<Int, String>): MovieSummary = MovieSummary(
        id = id,
        title = title.ifBlank { originalTitle.ifBlank { "Untitled" } },
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate.orEmpty(),
        originalLanguage = originalLanguage,
        voteAverage = voteAverage,
        genreNames = genreIds.mapNotNull { genreMap[it] }
    )

    private fun dateOffsetString(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
}
