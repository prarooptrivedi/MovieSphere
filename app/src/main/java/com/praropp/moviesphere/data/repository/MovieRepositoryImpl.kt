package com.praropp.moviesphere.data.repository

import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.data.remote.api.TmdbApiService
import com.praropp.moviesphere.di.IoDispatcher
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.model.MoviePage
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.util.Result
import kotlinx.coroutines.CoroutineDispatcher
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
