package com.praropp.moviesphere.domain.model

data class Cast(
    val id: Int,
    val name: String,
    val character: String,
    val profilePath: String?,
)
