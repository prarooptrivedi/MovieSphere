package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.util.Result

interface MovieRepository {
    suspend fun getPopularMovies(): Result<List<Movie>>
}
