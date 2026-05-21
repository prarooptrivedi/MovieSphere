package com.praropp.moviesphere.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.praropp.moviesphere.domain.repository.DownloadRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

/**
 * Purges encrypted video files whose 30-day window has elapsed.
 * Scheduled daily from MovieSphereApp.
 */
@HiltWorker
class ExpiredDownloadsWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val downloadRepository: DownloadRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val purged = downloadRepository.purgeExpired()
        Timber.d("ExpiredDownloadsWorker: purged $purged expired downloads")
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "expired_downloads_cleanup"
        const val TAG = "expired_downloads_cleanup"
    }
}
