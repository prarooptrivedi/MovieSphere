package com.praropp.moviesphere.data.repository

import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.data.remote.api.TmdbApiService
import com.praropp.moviesphere.di.IoDispatcher
import com.praropp.moviesphere.domain.model.Movie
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
}
