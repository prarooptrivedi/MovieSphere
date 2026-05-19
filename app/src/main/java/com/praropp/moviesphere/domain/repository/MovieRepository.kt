package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.AudioSubtitleInfo
import com.praropp.moviesphere.domain.model.Cast
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.model.MoviePage
import com.praropp.moviesphere.domain.util.Result
import kotlinx.coroutines.flow.Flow

interface MovieRepository {
    // Offline-first: emits Room cache immediately, refreshes from TMDB in the
    // background, then re-emits silently when fresh data lands.
    fun observePopularMovies(): Flow<List<Movie>>
    fun observeUpcomingMovies(): Flow<List<Movie>>
    fun observeTopRatedMovies(): Flow<List<Movie>>

    // Pure network sync used by WorkManager. No emissions, no UI side-effects.
    suspend fun refreshPopularMovies(): Result<Unit>
    suspend fun refreshUpcomingMovies(): Result<Unit>
    suspend fun refreshTopRatedMovies(): Result<Unit>

    suspend fun getPopularMovies(): Result<List<Movie>>
    suspend fun getPopularMoviesPaged(page: Int): Result<MoviePage>
    suspend fun getUpcomingMovies(page: Int): Result<MoviePage>
    suspend fun getTopRatedMovies(page: Int): Result<MoviePage>
    suspend fun getSimilarMovies(movieId: Int): Result<List<Movie>>
    suspend fun getMovieCredits(movieId: Int): Result<List<Cast>>
    suspend fun getAudioAndSubtitles(movieId: Int): Result<AudioSubtitleInfo>
    suspend fun getMovieTrailerKey(movieId: Int): Result<String?>
}
