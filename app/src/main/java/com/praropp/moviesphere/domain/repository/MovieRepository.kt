package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.model.MoviePage
import com.praropp.moviesphere.domain.util.Result

interface MovieRepository {
    suspend fun getPopularMovies(): Result<List<Movie>>
    suspend fun getPopularMoviesPaged(page: Int): Result<MoviePage>
    suspend fun getUpcomingMovies(page: Int): Result<MoviePage>
    suspend fun getTopRatedMovies(page: Int): Result<MoviePage>
    suspend fun getSimilarMovies(movieId: Int): Result<List<Movie>>
}
