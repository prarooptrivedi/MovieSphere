package com.praropp.moviesphere.domain.model

data class User(
    val uid: String,
    val email: String,
    val displayName: String?,
    val phoneNumber: String?,
)
