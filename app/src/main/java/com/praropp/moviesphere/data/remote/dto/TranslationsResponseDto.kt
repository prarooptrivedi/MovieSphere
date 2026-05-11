package com.praropp.moviesphere.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TranslationsResponseDto(
    @Json(name = "id")           val id: Int,
    @Json(name = "translations") val translations: List<TranslationDto>,
)

@JsonClass(generateAdapter = true)
data class TranslationDto(
    @Json(name = "iso_639_1")    val iso6391: String,
    @Json(name = "english_name") val englishName: String,
    @Json(name = "name")         val name: String,
)
