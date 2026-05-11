package com.praropp.moviesphere.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CreditsResponseDto(
    @Json(name = "id")   val id: Int,
    @Json(name = "cast") val cast: List<CastDto>,
)

@JsonClass(generateAdapter = true)
data class CastDto(
    @Json(name = "id")           val id: Int,
    @Json(name = "name")         val name: String,
    @Json(name = "character")    val character: String,
    @Json(name = "profile_path") val profilePath: String?,
    @Json(name = "order")        val order: Int,
)
