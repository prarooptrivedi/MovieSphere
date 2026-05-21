package com.praropp.moviesphere.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey @ColumnInfo(name = "movie_id") val movieId: Int,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "poster_path") val posterPath: String?,
    @ColumnInfo(name = "source_url") val sourceUrl: String,
    @ColumnInfo(name = "local_path") val localPath: String,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "device_token") val deviceToken: String,
    @ColumnInfo(name = "iv_base64") val ivBase64: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "downloaded_at") val downloadedAt: Long,
    @ColumnInfo(name = "expires_at") val expiresAt: Long,
    @ColumnInfo(name = "status") val status: String,
) {
    companion object {
        const val STATUS_PENDING     = "pending"
        const val STATUS_IN_PROGRESS = "in_progress"
        const val STATUS_COMPLETED   = "completed"
        const val STATUS_FAILED      = "failed"
        const val STATUS_EXPIRED     = "expired"
    }
}
