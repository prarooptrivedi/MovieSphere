package com.praropp.moviesphere.domain.usecase.clips

import com.praropp.moviesphere.domain.model.ClipVideo
import com.praropp.moviesphere.domain.repository.ClipsRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

class GetPopularClipsUseCase @Inject constructor(
    private val repository: ClipsRepository,
) {
    suspend operator fun invoke(page: Int, perPage: Int = 15): Result<List<ClipVideo>> =
        repository.getPopularClips(page = page, perPage = perPage)
}
