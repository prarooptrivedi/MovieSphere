package com.praropp.moviesphere.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MovieDetailsDto(
    @Json(name = "id")                val id: Int,
    @Json(name = "spoken_languages")  val spokenLanguages: List<SpokenLanguageDto>,
)

@JsonClass(generateAdapter = true)
data class SpokenLanguageDto(
    @Json(name = "english_name") val englishName: String,
    @Json(name = "iso_639_1")    val iso6391: String,
    @Json(name = "name")         val name: String,
)
