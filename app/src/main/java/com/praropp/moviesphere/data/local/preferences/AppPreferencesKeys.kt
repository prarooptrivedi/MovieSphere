package com.praropp.moviesphere.data.local.preferences

import androidx.datastore.preferences.core.longPreferencesKey

object AppPreferencesKeys {
    val POPULAR_MOVIES_LAST_SYNC = longPreferencesKey("popular_movies_last_sync")
    val UPCOMING_MOVIES_LAST_SYNC = longPreferencesKey("upcoming_movies_last_sync")
    val TOP_RATED_MOVIES_LAST_SYNC = longPreferencesKey("top_rated_movies_last_sync")
}
