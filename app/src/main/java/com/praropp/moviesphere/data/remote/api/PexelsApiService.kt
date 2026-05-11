package com.praropp.moviesphere.data.remote.api

import com.praropp.moviesphere.data.remote.dto.PexelsVideoListResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface PexelsApiService {
    @GET("popular")
    suspend fun getPopularVideos(
        @Query("per_page") perPage: Int = 15,
        @Query("page")     page: Int    = 1,
    ): PexelsVideoListResponseDto
}
