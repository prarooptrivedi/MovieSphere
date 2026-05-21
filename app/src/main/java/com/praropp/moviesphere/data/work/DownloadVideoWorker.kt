package com.praropp.moviesphere.data.work

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.praropp.moviesphere.core.notification.DownloadNotifications
import com.praropp.moviesphere.core.security.VideoEncryptionManager
import com.praropp.moviesphere.data.local.db.DownloadDao
import com.praropp.moviesphere.data.local.entity.DownloadEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.inject.Named

@HiltWorker
class DownloadVideoWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val downloadDao: DownloadDao,
    private val encryptionManager: VideoEncryptionManager,
    @Named("download") private val httpClient: OkHttpClient,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun getForegroundInfo(): ForegroundInfo =
        buildForegroundInfo("Preparing download", progressPercent = null)

    override suspend fun doWork(): Result {
        Timber.d("DownloadVideoWorker: doWork() start runAttempt=$runAttemptCount")

        val movieId = inputData.getInt(KEY_MOVIE_ID, -1)
        val videoUrl = inputData.getString(KEY_VIDEO_URL).orEmpty()
        if (movieId < 0 || videoUrl.isBlank()) {
            Timber.w("DownloadVideoWorker: missing input movieId=$movieId url=$videoUrl")
            return Result.failure()
        }

        runCatching {
            setForeground(buildForegroundInfo("Preparing download", progressPercent = null))
        }.onFailure { Timber.w(it, "DownloadVideoWorker: initial setForeground failed") }

        val row = downloadDao.getById(movieId) ?: run {
            Timber.w("DownloadVideoWorker: no row reserved for movieId=$movieId")
            return Result.failure()
        }

        downloadDao.updateStatus(movieId, DownloadEntity.STATUS_IN_PROGRESS)
        runCatching { setForeground(buildForegroundInfo(row.title, progressPercent = 0)) }

        val targetDir = File(appContext.filesDir, DOWNLOADS_DIR).apply { mkdirs() }
        val outFile = File(targetDir, "video_$movieId.enc")
        val iv = encryptionManager.newIv()
        val request = Request.Builder().url(videoUrl).build()

        return try {
            Timber.d("DownloadVideoWorker: GET %s", videoUrl)
            httpClient.newCall(request).execute().use { response ->
                Timber.d("DownloadVideoWorker: HTTP ${response.code} contentLength=${response.body?.contentLength()}")
                if (!response.isSuccessful) {
                    Timber.w("DownloadVideoWorker: HTTP ${response.code} for movieId=$movieId")
                    downloadDao.updateStatus(movieId, DownloadEntity.STATUS_FAILED)
                    return@use Result.failure(
                        workDataOf(KEY_ERROR to "HTTP ${response.code}")
                    )
                }
                val body = response.body ?: run {
                    downloadDao.updateStatus(movieId, DownloadEntity.STATUS_FAILED)
                    return@use Result.failure(workDataOf(KEY_ERROR to "Empty response"))
                }
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: 0L

                FileOutputStream(outFile).use { fileOut ->
                    encryptionManager
                        .encryptingStream(fileOut, row.userId, row.deviceToken, iv)
                        .use { cipherOut ->
                            body.byteStream().use { input ->
                                copyWithProgress(
                                    input = input,
                                    output = cipherOut,
                                    totalBytes = totalBytes,
                                    title = row.title,
                                )
                            }
                        }
                }

                val now = System.currentTimeMillis()
                val expiresAt = now + EXPIRY_WINDOW_MS
                downloadDao.upsert(
                    row.copy(
                        localPath    = outFile.absolutePath,
                        ivBase64     = encryptionManager.encodeIv(iv),
                        sizeBytes    = outFile.length(),
                        downloadedAt = now,
                        expiresAt    = expiresAt,
                        status       = DownloadEntity.STATUS_COMPLETED,
                    )
                )
                Timber.d("DownloadVideoWorker: completed movieId=$movieId bytes=${outFile.length()} expiresAt=$expiresAt")
                Result.success()
            }
        } catch (ce: CancellationException) {
            // Worker was cancelled via WorkManager (user tapped Cancel in the
            // notification or the UI). Tidy up the partial file; the repository
            // also removes the DB row so the UI snaps back to idle.
            Timber.d("DownloadVideoWorker: cancelled movieId=$movieId")
            runCatching { outFile.delete() }
            throw ce
        } catch (e: Exception) {
            Timber.e(e, "DownloadVideoWorker: failure movieId=$movieId")
            runCatching { outFile.delete() }
            downloadDao.updateStatus(movieId, DownloadEntity.STATUS_FAILED)
            val errorPayload = workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName))
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure(errorPayload)
        }
    }

    private suspend fun copyWithProgress(
        input: java.io.InputStream,
        output: OutputStream,
        totalBytes: Long,
        title: String,
    ) {
        val buffer = ByteArray(64 * 1024)
        var written = 0L
        var lastReportedPct = -1
        var lastNotifTimeMs = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            written += read

            val pct = if (totalBytes > 0) ((written * 100L) / totalBytes).toInt().coerceIn(0, 99) else null
            val now = System.currentTimeMillis()
            // Throttle setForeground / setProgress to ~3/sec.
            if (now - lastNotifTimeMs > 300 || pct != lastReportedPct) {
                lastNotifTimeMs = now
                lastReportedPct = pct ?: lastReportedPct
                setForeground(buildForegroundInfo(title, pct, written, totalBytes))
                setProgress(
                    workDataOf(
                        PROGRESS_PERCENT          to (pct ?: -1),
                        PROGRESS_BYTES_DOWNLOADED to written,
                        PROGRESS_BYTES_TOTAL      to totalBytes,
                    )
                )
            }
        }
        setForeground(buildForegroundInfo(title, 100, written, totalBytes))
        setProgress(
            workDataOf(
                PROGRESS_PERCENT          to 100,
                PROGRESS_BYTES_DOWNLOADED to written,
                PROGRESS_BYTES_TOTAL      to (if (totalBytes > 0) totalBytes else written),
            )
        )
    }

    private fun buildForegroundInfo(
        title: String,
        progressPercent: Int?,
        bytesDownloaded: Long = 0L,
        bytesTotal: Long = 0L,
    ): ForegroundInfo {
        val cancelIntent = WorkManager.getInstance(appContext).createCancelPendingIntent(id)
        val notification = DownloadNotifications.buildProgress(
            context = appContext,
            title = title,
            progressPercent = progressPercent,
            bytesDownloaded = bytesDownloaded,
            bytesTotal = bytesTotal,
            cancelIntent = cancelIntent,
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val KEY_MOVIE_ID  = "movie_id"
        const val KEY_VIDEO_URL = "video_url"
        const val KEY_ERROR = "error_message"
        const val PROGRESS_PERCENT = "progress_percent"
        const val PROGRESS_BYTES_DOWNLOADED = "progress_bytes_downloaded"
        const val PROGRESS_BYTES_TOTAL = "progress_bytes_total"
        const val TAG = "download_video"
        const val DOWNLOADS_DIR = "downloads"

        private const val NOTIFICATION_ID = 4242

        private const val EXPIRY_WINDOW_MS = 30L * 24L * 60L * 60L * 1000L
        private const val MAX_ATTEMPTS = 3

        fun uniqueWorkName(movieId: Int): String = "download_video_$movieId"
    }
}
