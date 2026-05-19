package com.praropp.moviesphere.data.mapper

import com.praropp.moviesphere.data.local.entity.MovieEntity
import com.praropp.moviesphere.data.remote.dto.MovieDto
import com.praropp.moviesphere.domain.model.Movie

fun MovieDto.toDomain(): Movie = Movie(
    id           = id,
    title        = title,
    backdropPath = backdropPath,
    posterPath   = posterPath,
    overview     = overview,
    releaseDate  = releaseDate,
    voteAverage  = voteAverage,
    genreIds     = genreIds,
)

fun MovieEntity.toDomain(): Movie = Movie(
    id           = id,
    title        = title,
    backdropPath = backdropPath,
    posterPath   = posterPath,
    overview     = overview,
    releaseDate  = releaseDate,
    voteAverage  = voteAverage,
    genreIds     = genreIds,
)

fun Movie.toEntity(listType: String, displayOrder: Int): MovieEntity = MovieEntity(
    id           = id,
    listType     = listType,
    title        = title,
    backdropPath = backdropPath,
    posterPath   = posterPath,
    overview     = overview,
    releaseDate  = releaseDate,
    voteAverage  = voteAverage,
    genreIds     = genreIds,
    displayOrder = displayOrder,
)
