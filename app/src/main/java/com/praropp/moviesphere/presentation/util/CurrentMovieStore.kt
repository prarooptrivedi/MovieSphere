package com.praropp.moviesphere.presentation.util

import com.praropp.moviesphere.domain.model.Movie
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CurrentMovieStore @Inject constructor() {
    var selectedMovie: Movie? = null

    /**
     * When non-null, the video player should ignore the default streaming
     * source and play the encrypted download for this movie id. The player
     * reads-and-clears this on launch so subsequent Plays default back to
     * streaming.
     */
    var playFromDownloadMovieId: Int? = null
}
