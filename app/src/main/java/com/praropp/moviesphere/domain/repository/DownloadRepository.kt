package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.DownloadProgress
import com.praropp.moviesphere.domain.model.DownloadedVideo
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.util.Result
import kotlinx.coroutines.flow.Flow
import java.io.InputStream

interface DownloadRepository {

    /**
     * Enqueues a background download of [videoUrl] for [movie]. The video is
     * stream-encrypted with an AES-256-GCM key bound to the current user and
     * device, and stored in app-private storage. The download expires 30 days
     * from completion.
     */
    suspend fun enqueueDownload(movie: Movie, videoUrl: String): Result<Unit>

    /** Active (non-expired, completed) downloads for the signed-in user. */
    fun observeDownloads(): Flow<List<DownloadedVideo>>

    suspend fun getDownload(movieId: Int): DownloadedVideo?

    /** Live progress for [movieId] (status + %). Emits the latest state for the UI. */
    fun observeProgress(movieId: Int): Flow<DownloadProgress>

    /**
     * Opens a decrypted stream for playback. Returns Error if the download is
     * missing, expired, or belongs to a different user/device.
     */
    suspend fun openDecryptedStream(movieId: Int): Result<InputStream>

    /**
     * Decrypts the stored video into a temporary cache file the player can read
     * directly, and returns the file path. The cache file lives in the app's
     * private cacheDir and is overwritten on each call.
     */
    suspend fun prepareDecryptedFile(movieId: Int): Result<String>

    suspend fun deleteDownload(movieId: Int): Result<Unit>

    /**
     * Cancels an in-progress download. The worker is stopped, the partial
     * encrypted file is removed, and the DB row is dropped so the UI returns
     * to the idle "Download" state.
     */
    suspend fun cancelDownload(movieId: Int): Result<Unit>

    /** Removes downloads whose 30-day window has elapsed. */
    suspend fun purgeExpired(): Int
}
