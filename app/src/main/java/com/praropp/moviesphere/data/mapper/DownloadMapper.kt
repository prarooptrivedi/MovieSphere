package com.praropp.moviesphere.data.mapper

import com.praropp.moviesphere.data.local.entity.DownloadEntity
import com.praropp.moviesphere.domain.model.DownloadStatus
import com.praropp.moviesphere.domain.model.DownloadedVideo

fun DownloadEntity.toDomain(): DownloadedVideo = DownloadedVideo(
    movieId = movieId,
    title = title,
    posterPath = posterPath,
    localPath = localPath,
    sizeBytes = sizeBytes,
    downloadedAt = downloadedAt,
    expiresAt = expiresAt,
    status = when (status) {
        DownloadEntity.STATUS_PENDING     -> DownloadStatus.PENDING
        DownloadEntity.STATUS_IN_PROGRESS -> DownloadStatus.IN_PROGRESS
        DownloadEntity.STATUS_COMPLETED   -> DownloadStatus.COMPLETED
        DownloadEntity.STATUS_FAILED      -> DownloadStatus.FAILED
        DownloadEntity.STATUS_EXPIRED     -> DownloadStatus.EXPIRED
        else                              -> DownloadStatus.FAILED
    },
)
