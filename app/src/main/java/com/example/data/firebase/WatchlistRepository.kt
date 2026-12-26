package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.tmdb.MovieSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WatchlistRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to manage your watchlist.")

    fun observeWatchlist(): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/watchlist"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveMovie(
        movie: MovieSummary,
        category: WatchlistCategory
    ): Result<Unit> {
        val movieId = movie.id.toString()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watchlist/$movieId"
        return try {
            val uid = requireUserId()
            require(movie.id > 0) { "Invalid TMDB movie ID." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("watchlist")
                .document(movieId)
            docPath = docRef.path

            val safeTitle = movie.title.trim().take(300).ifBlank { "Untitled" }
            val safeLang = movie.originalLanguage.trim().take(16).ifBlank { "en" }
            val safeVote = movie.voteAverage.coerceIn(0.0, 10.0)
            val safeGenres = movie.genreNames.joinToString(", ").take(200)

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "tmdbId" to movie.id.toLong(),
                "title" to safeTitle,
                "originalLanguage" to safeLang,
                "voteAverage" to safeVote,
                "listCategory" to category.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            movie.posterPath?.take(300)?.let { payload["posterPath"] = it }
            movie.backdropPath?.take(300)?.let { payload["backdropPath"] = it }
            if (movie.releaseDate.isNotBlank()) payload["releaseDate"] = movie.releaseDate.take(40)
            if (safeGenres.isNotBlank()) payload["genreSummary"] = safeGenres

            val filtered = payload.filterValues { it != null }
            docRef.set(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCategory(
        movieId: Int,
        newCategory: WatchlistCategory
    ): Result<Unit> {
        val docId = movieId.toString()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watchlist/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("watchlist")
                .document(docId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "listCategory" to newCategory.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeMovie(movieId: Int): Result<Unit> {
        val docId = movieId.toString()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watchlist/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("watchlist")
                .document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
