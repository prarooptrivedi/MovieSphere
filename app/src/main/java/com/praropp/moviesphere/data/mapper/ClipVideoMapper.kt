package com.praropp.moviesphere.data.mapper

import com.praropp.moviesphere.data.remote.dto.PexelsVideoDto
import com.praropp.moviesphere.domain.model.ClipVideo

fun PexelsVideoDto.toDomain(): ClipVideo {
    val videoUrl = videoFiles
        .filter { it.fileType == "video/mp4" }
        .let { files ->
            files.firstOrNull { it.quality == "hd" }
                ?: files.firstOrNull { it.quality == "sd" }
                ?: files.firstOrNull()
        }?.link.orEmpty()

    return ClipVideo(
        id              = id,
        thumbnailUrl    = image,
        videoUrl        = videoUrl,
        authorName      = user.name,
        durationSeconds = duration,
    )
}
