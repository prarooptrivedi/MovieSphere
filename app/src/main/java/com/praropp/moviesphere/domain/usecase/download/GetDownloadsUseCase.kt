package com.praropp.moviesphere.domain.usecase.download

import com.praropp.moviesphere.domain.model.DownloadedVideo
import com.praropp.moviesphere.domain.repository.DownloadRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetDownloadsUseCase @Inject constructor(
    private val repository: DownloadRepository,
) {
    operator fun invoke(): Flow<List<DownloadedVideo>> = repository.observeDownloads()
}
