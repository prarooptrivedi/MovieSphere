package com.praropp.moviesphere.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class VideosResponseDto(
    @Json(name = "id")      val id: Int,
    @Json(name = "results") val results: List<VideoDto>,
)

@JsonClass(generateAdapter = true)
data class VideoDto(
    @Json(name = "key")      val key: String,
    @Json(name = "site")     val site: String,
    @Json(name = "type")     val type: String,
    @Json(name = "official") val official: Boolean,
)
