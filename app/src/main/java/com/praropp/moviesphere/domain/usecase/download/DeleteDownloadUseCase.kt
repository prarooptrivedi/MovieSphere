package com.praropp.moviesphere.domain.usecase.download

import com.praropp.moviesphere.domain.repository.DownloadRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

class DeleteDownloadUseCase @Inject constructor(
    private val repository: DownloadRepository,
) {
    suspend operator fun invoke(movieId: Int): Result<Unit> = repository.deleteDownload(movieId)
}
