package com.praropp.moviesphere.data.repository

import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.data.remote.api.PexelsApiService
import com.praropp.moviesphere.di.IoDispatcher
import com.praropp.moviesphere.domain.model.ClipVideo
import com.praropp.moviesphere.domain.repository.ClipsRepository
import com.praropp.moviesphere.domain.util.Result
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClipsRepositoryImpl @Inject constructor(
    private val pexelsApiService: PexelsApiService,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ClipsRepository {

    override suspend fun getPopularClips(page: Int, perPage: Int): Result<List<ClipVideo>> =
        withContext(ioDispatcher) {
            try {
                val response = pexelsApiService.getPopularVideos(perPage = perPage, page = page)
                val clips = response.videos
                    .filter { it.videoFiles.isNotEmpty() }
                    .map { it.toDomain() }
                Result.Success(clips)
            } catch (e: Exception) {
                Result.Error(e.message ?: "Failed to load clips")
            }
        }
}
