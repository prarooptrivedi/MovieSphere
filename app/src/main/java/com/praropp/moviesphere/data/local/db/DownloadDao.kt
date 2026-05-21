package com.praropp.moviesphere.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.praropp.moviesphere.data.local.entity.DownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Query("SELECT * FROM downloads WHERE movie_id = :movieId LIMIT 1")
    suspend fun getById(movieId: Int): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE movie_id = :movieId LIMIT 1")
    fun observeById(movieId: Int): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE user_id = :userId AND status = 'completed' AND expires_at > :now ORDER BY downloaded_at DESC")
    fun observeActiveForUser(userId: String, now: Long): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'completed' AND expires_at <= :now")
    suspend fun getExpired(now: Long): List<DownloadEntity>

    @Query("UPDATE downloads SET status = :status WHERE movie_id = :movieId")
    suspend fun updateStatus(movieId: Int, status: String)

    @Query("DELETE FROM downloads WHERE movie_id = :movieId")
    suspend fun deleteById(movieId: Int)
}
