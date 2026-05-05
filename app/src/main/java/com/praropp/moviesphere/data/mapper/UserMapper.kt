package com.praropp.moviesphere.data.mapper

import com.google.firebase.auth.FirebaseUser
import com.praropp.moviesphere.domain.model.User

fun FirebaseUser.toDomain(): User = User(
    uid         = uid,
    email       = email ?: "",
    displayName = displayName,
    phoneNumber = phoneNumber,
)
