package com.praropp.moviesphere.domain.usecase.movie

import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveTopRatedMoviesUseCase @Inject constructor(
    private val repository: MovieRepository,
) {
    operator fun invoke(): Flow<List<Movie>> = repository.observeTopRatedMovies()
}
