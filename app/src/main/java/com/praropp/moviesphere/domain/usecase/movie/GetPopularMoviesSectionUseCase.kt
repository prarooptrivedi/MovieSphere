package com.praropp.moviesphere.domain.usecase.movie

import com.praropp.moviesphere.domain.model.MoviePage
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

class GetPopularMoviesSectionUseCase @Inject constructor(
    private val repository: MovieRepository,
) {
    suspend operator fun invoke(page: Int = 1): Result<MoviePage> =
        repository.getPopularMoviesPaged(page)
}
