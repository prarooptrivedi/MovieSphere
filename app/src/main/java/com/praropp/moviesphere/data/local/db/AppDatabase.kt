package com.praropp.moviesphere.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.praropp.moviesphere.data.local.entity.DownloadEntity
import com.praropp.moviesphere.data.local.entity.MovieEntity

@Database(
    entities = [MovieEntity::class, DownloadEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        const val DATABASE_NAME = "moviesphere_database"
    }
}
