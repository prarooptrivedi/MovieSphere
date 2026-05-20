package com.praropp.moviesphere.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("app_preferences")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val dataStore = context.dataStore

    suspend fun savePopularMoviesLastSync(timestampMs: Long) =
        save(AppPreferencesKeys.POPULAR_MOVIES_LAST_SYNC, timestampMs)

    suspend fun getPopularMoviesLastSync(): Long =
        readLong(AppPreferencesKeys.POPULAR_MOVIES_LAST_SYNC)

    fun observePopularMoviesLastSync(): Flow<Long> =
        observeLong(AppPreferencesKeys.POPULAR_MOVIES_LAST_SYNC)

    suspend fun saveUpcomingMoviesLastSync(timestampMs: Long) =
        save(AppPreferencesKeys.UPCOMING_MOVIES_LAST_SYNC, timestampMs)

    suspend fun getUpcomingMoviesLastSync(): Long =
        readLong(AppPreferencesKeys.UPCOMING_MOVIES_LAST_SYNC)

    suspend fun saveTopRatedMoviesLastSync(timestampMs: Long) =
        save(AppPreferencesKeys.TOP_RATED_MOVIES_LAST_SYNC, timestampMs)

    suspend fun getTopRatedMoviesLastSync(): Long =
        readLong(AppPreferencesKeys.TOP_RATED_MOVIES_LAST_SYNC)

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private suspend fun save(key: Preferences.Key<Long>, value: Long) {
        dataStore.edit { it[key] = value }
    }

    private suspend fun readLong(key: Preferences.Key<Long>): Long =
        dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()[key] ?: 0L

    private fun observeLong(key: Preferences.Key<Long>): Flow<Long> =
        dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it[key] ?: 0L }
}
