package com.praropp.moviesphere.data.mapper

import com.praropp.moviesphere.data.remote.dto.CastDto
import com.praropp.moviesphere.domain.model.Cast

fun CastDto.toDomain(): Cast = Cast(
    id          = id,
    name        = name,
    character   = character,
    profilePath = profilePath,
)
