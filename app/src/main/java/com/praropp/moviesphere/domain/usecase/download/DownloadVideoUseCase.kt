package com.praropp.moviesphere.domain.usecase.download

import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.repository.DownloadRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

class DownloadVideoUseCase @Inject constructor(
    private val repository: DownloadRepository,
) {
    suspend operator fun invoke(movie: Movie, videoUrl: String): Result<Unit> =
        repository.enqueueDownload(movie, videoUrl)
}
