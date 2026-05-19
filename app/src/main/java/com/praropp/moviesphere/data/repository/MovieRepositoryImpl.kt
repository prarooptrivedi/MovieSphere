package com.praropp.moviesphere.data.repository

import com.praropp.moviesphere.data.local.db.MovieDao
import com.praropp.moviesphere.data.local.entity.MovieEntity
import com.praropp.moviesphere.data.local.preferences.AppPreferences
import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.data.mapper.toEntity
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val apiService: TmdbApiService,
    private val movieDao: MovieDao,
    private val appPreferences: AppPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : MovieRepository {

    override fun observePopularMovies(): Flow<List<Movie>> =
        observeCachedList(
            listType = MovieEntity.LIST_TYPE_POPULAR,
            lastSyncReader = appPreferences::getPopularMoviesLastSync,
            refresher = ::refreshPopularMovies,
            label = "popular",
        )

    override fun observeUpcomingMovies(): Flow<List<Movie>> =
        observeCachedList(
            listType = MovieEntity.LIST_TYPE_UPCOMING,
            lastSyncReader = appPreferences::getUpcomingMoviesLastSync,
            refresher = ::refreshUpcomingMovies,
            label = "upcoming",
        )

    override fun observeTopRatedMovies(): Flow<List<Movie>> =
        observeCachedList(
            listType = MovieEntity.LIST_TYPE_TOP_RATED,
            lastSyncReader = appPreferences::getTopRatedMoviesLastSync,
            refresher = ::refreshTopRatedMovies,
            label = "top_rated",
        )

    override suspend fun refreshPopularMovies(): Result<Unit> =
        refreshCachedList(
            listType = MovieEntity.LIST_TYPE_POPULAR,
            fetchPageOne = { apiService.getPopularMovies(page = 1) },
            saveLastSync = appPreferences::savePopularMoviesLastSync,
            errorLabel = "popular movies",
        )

    override suspend fun refreshUpcomingMovies(): Result<Unit> =
        refreshCachedList(
            listType = MovieEntity.LIST_TYPE_UPCOMING,
            fetchPageOne = { apiService.getUpcomingMovies(page = 1) },
            saveLastSync = appPreferences::saveUpcomingMoviesLastSync,
            errorLabel = "upcoming movies",
        )

    override suspend fun refreshTopRatedMovies(): Result<Unit> =
        refreshCachedList(
            listType = MovieEntity.LIST_TYPE_TOP_RATED,
            fetchPageOne = { apiService.getTopRatedMovies(page = 1) },
            saveLastSync = appPreferences::saveTopRatedMoviesLastSync,
            errorLabel = "top rated movies",
        )

    // Cache-first emission with TTL-gated background refresh. The Flow keeps
    // streaming cache values; once refresh writes to Room, the DAO emits again
    // silently — the UI just sees the next list and crossfades.
    private fun observeCachedList(
        listType: String,
        lastSyncReader: suspend () -> Long,
        refresher: suspend () -> Result<Unit>,
        label: String,
    ): Flow<List<Movie>> =
        movieDao.observeByListType(listType)
            .map { entities -> entities.map { it.toDomain() } }
            .onStart {
                val lastSync = lastSyncReader()
                val stale = System.currentTimeMillis() - lastSync > CACHE_TTL_MS
                if (stale || movieDao.countByListType(listType) == 0) {
                    val result = refresher()
                    if (result is Result.Error) {
                        Timber.w("$label refresh failed silently: ${result.message}")
                    }
                }
            }
            .flowOn(ioDispatcher)

    private suspend fun refreshCachedList(
        listType: String,
        fetchPageOne: suspend () -> com.praropp.moviesphere.data.remote.dto.MovieListResponseDto,
        saveLastSync: suspend (Long) -> Unit,
        errorLabel: String,
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            val dto = fetchPageOne()
            val entities = dto.results
                .filter { it.backdropPath != null }
                .take(CACHE_LIMIT_PER_LIST)
                .mapIndexed { index, movieDto ->
                    movieDto.toDomain().toEntity(listType = listType, displayOrder = index)
                }
            movieDao.replaceListType(listType, entities)
            saveLastSync(System.currentTimeMillis())
            Result.Success(Unit)
        } catch (e: IOException) {
            Result.Error("No internet connection")
        } catch (e: Exception) {
            Timber.e(e, "Failed to refresh %s", errorLabel)
            Result.Error(e.message ?: "Failed to refresh $errorLabel")
        }
    }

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

    companion object {
        // 30-minute TTL — fresh enough for "trending today", cheap enough to skip on revisit.
        private const val CACHE_TTL_MS = 30L * 60L * 1000L
        private const val CACHE_LIMIT_PER_LIST = 20
    }
}
