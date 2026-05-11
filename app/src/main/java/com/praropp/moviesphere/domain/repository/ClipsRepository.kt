package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.ClipVideo
import com.praropp.moviesphere.domain.util.Result

interface ClipsRepository {
    suspend fun getPopularClips(page: Int, perPage: Int = 15): Result<List<ClipVideo>>
}
