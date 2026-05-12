package com.praropp.moviesphere.data.repository

import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.domain.model.AudioSubtitleInfo
import com.praropp.moviesphere.domain.model.Cast
import com.praropp.moviesphere.data.remote.api.TmdbApiService
import com.praropp.moviesphere.di.IoDispatcher
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.model.MoviePage
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.util.Result
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val apiService: TmdbApiService,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : MovieRepository {

    override suspend fun getPopularMovies(): Result<List<Movie>> =
        withContext(ioDispatcher) {
            try {
                val dto = apiService.getPopularMovies()
                val movies = dto.results
                    .filter { it.backdropPath != null }
                    .shuffled()
                    .take(10)
                    .map { it.toDomain() }
                Result.Success(movies)
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch movies")
            }
        }

    override suspend fun getPopularMoviesPaged(page: Int): Result<MoviePage> =
        withContext(ioDispatcher) {
            try {
                val dto = apiService.getPopularMovies(page)
                Result.Success(
                    MoviePage(
                        movies = dto.results.map { it.toDomain() },
                        currentPage = dto.page,
                        totalPages = dto.totalPages,
                    )
                )
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch popular movies")
            }
        }

    override suspend fun getTopRatedMovies(page: Int): Result<MoviePage> =
        withContext(ioDispatcher) {
            try {
                val dto = apiService.getTopRatedMovies(page)
                Result.Success(
                    MoviePage(
                        movies = dto.results.map { it.toDomain() },
                        currentPage = dto.page,
                        totalPages = dto.totalPages,
                    )
                )
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch top rated movies")
            }
        }

    override suspend fun getAudioAndSubtitles(movieId: Int): Result<AudioSubtitleInfo> =
        withContext(ioDispatcher) {
            try {
                // Fetch both endpoints in parallel
                val detailsDeferred      = async { apiService.getMovieDetails(movieId) }
                val translationsDeferred = async { apiService.getMovieTranslations(movieId) }

                val details      = detailsDeferred.await()
                val translations = translationsDeferred.await()

                val audio = details.spokenLanguages
                    .map { it.englishName.ifBlank { it.name } }
                    .filter { it.isNotBlank() }
                    .distinct()

                val subtitles = translations.translations
                    .map { it.englishName.ifBlank { it.name } }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()

                Result.Success(AudioSubtitleInfo(audioLanguages = audio, subtitleLanguages = subtitles))
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch audio/subtitle info")
            }
        }

    override suspend fun getMovieCredits(movieId: Int): Result<List<Cast>> =
        withContext(ioDispatcher) {
            try {
                val dto = apiService.getMovieCredits(movieId)
                // Keep billed cast only (order < 20) and drop entries with no profile photo
                val cast = dto.cast
                    .filter { it.order < 20 }
                    .sortedBy { it.order }
                    .map { it.toDomain() }
                Result.Success(cast)
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch credits")
            }
        }

    override suspend fun getMovieTrailerKey(movieId: Int): Result<String?> =
        withContext(ioDispatcher) {
            try {
                val videos = apiService.getMovieVideos(movieId).results
                    .filter { it.site == "YouTube" }
                val key = videos.firstOrNull { it.official && it.type == "Teaser" }?.key
                    ?: videos.firstOrNull { it.official && it.type == "Trailer" }?.key
                    ?: videos.firstOrNull { it.type == "Teaser" }?.key
                    ?: videos.firstOrNull { it.type == "Trailer" }?.key
                Result.Success(key)
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch trailer")
            }
        }

    override suspend fun getSimilarMovies(movieId: Int): Result<List<Movie>> =
        withContext(ioDispatcher) {
            try {
                val dto = apiService.getSimilarMovies(movieId)
                Result.Success(dto.results.map { it.toDomain() })
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch similar movies")
            }
        }

    override suspend fun getUpcomingMovies(page: Int): Result<MoviePage> =
        withContext(ioDispatcher) {
            try {
                val dto = apiService.getUpcomingMovies(page)
                Result.Success(
                    MoviePage(
                        movies = dto.results.map { it.toDomain() },
                        currentPage = dto.page,
                        totalPages = dto.totalPages,
                    )
                )
            } catch (e: IOException) {
                Result.Error("No internet connection")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to fetch upcoming movies")
            }
        }
}
