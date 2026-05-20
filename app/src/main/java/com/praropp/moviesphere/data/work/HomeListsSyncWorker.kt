package com.praropp.moviesphere.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.util.Result as DomainResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import timber.log.Timber

@HiltWorker
class HomeListsSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val movieRepository: MovieRepository,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = coroutineScope {
        Timber.d("HomeListsSyncWorker: starting")
        val results = listOf(
            async { movieRepository.refreshPopularMovies() },
            async { movieRepository.refreshUpcomingMovies() },
            async { movieRepository.refreshTopRatedMovies() },
        ).awaitAll()

        val errors = results.filterIsInstance<DomainResult.Error>()
        when {
            errors.isEmpty() -> {
                Timber.d("HomeListsSyncWorker: all lists refreshed")
                Result.success()
            }
            errors.size == results.size -> {
                Timber.w("HomeListsSyncWorker: all refreshes failed — retrying with backoff")
                Result.retry()
            }
            else -> {
                Timber.w("HomeListsSyncWorker: partial success (${errors.size} of ${results.size} failed)")
                Result.success()
            }
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "home_lists_sync"
        const val TAG = "home_lists_sync"
    }
}
