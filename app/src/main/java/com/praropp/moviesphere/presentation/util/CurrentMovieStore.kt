package com.praropp.moviesphere.presentation.util

import com.praropp.moviesphere.domain.model.Movie
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CurrentMovieStore @Inject constructor() {
    var selectedMovie: Movie? = null
}
