package com.praropp.moviesphere.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.praropp.moviesphere.core.security.VideoEncryptionManager
import com.praropp.moviesphere.data.local.db.DownloadDao
import com.praropp.moviesphere.data.local.entity.DownloadEntity
import com.praropp.moviesphere.data.local.preferences.AuthPreferences
import com.praropp.moviesphere.data.local.preferences.DeviceTokenProvider
import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.data.work.DownloadVideoWorker
import com.praropp.moviesphere.di.IoDispatcher
import com.praropp.moviesphere.domain.model.DownloadProgress
import com.praropp.moviesphere.domain.model.DownloadStatus
import com.praropp.moviesphere.domain.model.DownloadedVideo
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.repository.DownloadRepository
import com.praropp.moviesphere.domain.util.Result
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.work.WorkInfo
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadDao: DownloadDao,
    private val authPreferences: AuthPreferences,
    private val deviceTokenProvider: DeviceTokenProvider,
    private val encryptionManager: VideoEncryptionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DownloadRepository {

    override suspend fun enqueueDownload(movie: Movie, videoUrl: String): Result<Unit> =
        withContext(ioDispatcher) {
            val userId = authPreferences.getUid()
                ?: return@withContext Result.Error("Not signed in")

            // Reserve a row up front so the UI can show "Pending" immediately.
            val now = System.currentTimeMillis()
            val placeholder = DownloadEntity(
                movieId      = movie.id,
                title        = movie.title,
                posterPath   = movie.posterPath,
                sourceUrl    = videoUrl,
                localPath    = "",
                userId       = userId,
                deviceToken  = deviceTokenProvider.getDeviceToken(),
                ivBase64     = "",
                sizeBytes    = 0L,
                downloadedAt = now,
                expiresAt    = now + EXPIRY_WINDOW_MS,
                status       = DownloadEntity.STATUS_PENDING,
            )
            downloadDao.upsert(placeholder)

            val input = Data.Builder()
                .putInt(DownloadVideoWorker.KEY_MOVIE_ID, movie.id)
                .putString(DownloadVideoWorker.KEY_VIDEO_URL, videoUrl)
                .build()

            val request = OneTimeWorkRequestBuilder<DownloadVideoWorker>()
                .setInputData(input)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .addTag(DownloadVideoWorker.TAG)
                .build()

            // REPLACE so retries from the UI actually re-run the worker instead of
            // being silently dropped because of a prior failed/cancelled job.
            WorkManager.getInstance(context).enqueueUniqueWork(
                DownloadVideoWorker.uniqueWorkName(movie.id),
                ExistingWorkPolicy.REPLACE,
                request,
            )
            Timber.d("DownloadRepo: enqueued download movieId=${movie.id} url=$videoUrl")
            Result.Success(Unit)
        }

    override fun observeDownloads(): Flow<List<DownloadedVideo>> {
        val userId = authPreferences.getUid() ?: return flowOf(emptyList())
        return downloadDao
            .observeActiveForUser(userId, System.currentTimeMillis())
            .map { rows -> rows.map { it.toDomain() } }
    }

    override suspend fun getDownload(movieId: Int): DownloadedVideo? =
        withContext(ioDispatcher) { downloadDao.getById(movieId)?.toDomain() }

    override fun observeProgress(movieId: Int): Flow<DownloadProgress> {
        // WorkManager carries the live percent + byte counts while the worker
        // runs; the DB row is the source of truth before enqueue and after
        // completion. We merge them so the UI gets a single, consistent stream.
        val workFlow = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(DownloadVideoWorker.uniqueWorkName(movieId))

        val rowFlow = downloadDao.observeById(movieId)

        return combine(workFlow, rowFlow) { workInfos, row ->
            val latest = workInfos.maxByOrNull { it.generation }
            val active = workInfos.firstOrNull {
                it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED
            }
            val percent = active?.progress?.getInt(DownloadVideoWorker.PROGRESS_PERCENT, -1)
                ?.takeIf { it >= 0 }
            val bytesDownloaded = active?.progress?.getLong(DownloadVideoWorker.PROGRESS_BYTES_DOWNLOADED, 0L) ?: 0L
            val bytesTotal      = active?.progress?.getLong(DownloadVideoWorker.PROGRESS_BYTES_TOTAL, 0L)      ?: 0L

            val status = when {
                active?.state == WorkInfo.State.RUNNING  -> DownloadStatus.IN_PROGRESS
                active?.state == WorkInfo.State.ENQUEUED -> DownloadStatus.PENDING
                latest?.state == WorkInfo.State.FAILED   -> DownloadStatus.FAILED
                row != null                              -> row.toDomain().status
                else                                     -> null
            }
            val errorMessage = if (latest?.state == WorkInfo.State.FAILED)
                latest.outputData.getString(DownloadVideoWorker.KEY_ERROR)
            else null

            DownloadProgress(
                status = status,
                percent = percent,
                bytesDownloaded = bytesDownloaded,
                bytesTotal = bytesTotal,
                errorMessage = errorMessage,
            )
        }.distinctUntilChanged()
    }

    override suspend fun cancelDownload(movieId: Int): Result<Unit> = withContext(ioDispatcher) {
        // Cancel the worker; its coroutine will wind down (CancellationException
        // bubbles through the finally / catch path in the worker, which cleans
        // up the partial file). Then we also remove the DB row so the UI
        // returns to the idle state immediately, even before WorkManager
        // updates its own internal state.
        WorkManager.getInstance(context)
            .cancelUniqueWork(DownloadVideoWorker.uniqueWorkName(movieId))

        val row = downloadDao.getById(movieId)
        if (row != null) {
            runCatching { if (row.localPath.isNotEmpty()) File(row.localPath).delete() }
            downloadDao.deleteById(movieId)
        }
        Timber.d("DownloadRepo: cancelled download movieId=%d", movieId)
        Result.Success(Unit)
    }

    override suspend fun openDecryptedStream(movieId: Int): Result<InputStream> =
        withContext(ioDispatcher) {
            val row = downloadDao.getById(movieId)
                ?: return@withContext Result.Error("Download not found")

            val currentUser = authPreferences.getUid()
                ?: return@withContext Result.Error("Not signed in")
            val currentDevice = deviceTokenProvider.getDeviceToken()

            if (row.userId != currentUser || row.deviceToken != currentDevice) {
                return@withContext Result.Error("Download not authorised for this user/device")
            }
            if (row.status != DownloadEntity.STATUS_COMPLETED) {
                return@withContext Result.Error("Download is not ready")
            }
            if (System.currentTimeMillis() >= row.expiresAt) {
                downloadDao.updateStatus(movieId, DownloadEntity.STATUS_EXPIRED)
                runCatching { File(row.localPath).delete() }
                return@withContext Result.Error("Download has expired")
            }

            val file = File(row.localPath)
            if (!file.exists()) {
                downloadDao.updateStatus(movieId, DownloadEntity.STATUS_FAILED)
                return@withContext Result.Error("Local file missing")
            }

            try {
                val iv = encryptionManager.decodeIv(row.ivBase64)
                val stream = encryptionManager.decryptingStream(
                    input = file.inputStream(),
                    userId = row.userId,
                    deviceToken = row.deviceToken,
                    iv = iv,
                )
                Result.Success(stream)
            } catch (e: Exception) {
                Timber.e(e, "Failed to open decrypted stream for movie %d", movieId)
                Result.Error(e.message ?: "Decryption failed", e)
            }
        }

    override suspend fun prepareDecryptedFile(movieId: Int): Result<String> =
        withContext(ioDispatcher) {
            when (val streamResult = openDecryptedStream(movieId)) {
                is Result.Error   -> Result.Error(streamResult.message, streamResult.exception)
                Result.Loading    -> Result.Error("Loading")
                is Result.Success -> {
                    val cacheDir = File(context.cacheDir, "decrypted").apply { mkdirs() }
                    val outFile = File(cacheDir, "play_$movieId.mp4")
                    try {
                        streamResult.data.use { input ->
                            outFile.outputStream().use { input.copyTo(it, bufferSize = 64 * 1024) }
                        }
                        Result.Success(outFile.absolutePath)
                    } catch (e: Exception) {
                        Timber.e(e, "prepareDecryptedFile failed for movie %d", movieId)
                        runCatching { outFile.delete() }
                        Result.Error(e.message ?: "Failed to prepare playback", e)
                    }
                }
            }
        }

    override suspend fun deleteDownload(movieId: Int): Result<Unit> =
        withContext(ioDispatcher) {
            val row = downloadDao.getById(movieId)
                ?: return@withContext Result.Success(Unit)
            runCatching { File(row.localPath).delete() }
            downloadDao.deleteById(movieId)
            Result.Success(Unit)
        }

    override suspend fun purgeExpired(): Int = withContext(ioDispatcher) {
        val expired = downloadDao.getExpired(System.currentTimeMillis())
        expired.forEach { row ->
            runCatching { File(row.localPath).delete() }
            downloadDao.deleteById(row.movieId)
        }
        expired.size
    }

    private companion object {
        const val EXPIRY_WINDOW_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
