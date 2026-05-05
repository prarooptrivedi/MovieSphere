package com.praropp.moviesphere.domain.usecase.movie

import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

class GetPopularMoviesUseCase @Inject constructor(
    private val repository: MovieRepository,
) {
    suspend operator fun invoke(): Result<List<Movie>> = repository.getPopularMovies()
}
