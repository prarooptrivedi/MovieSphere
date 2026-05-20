package com.praropp.moviesphere.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.praropp.moviesphere.data.local.entity.MovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {

    @Query("SELECT * FROM movies WHERE list_type = :listType ORDER BY display_order ASC")
    fun observeByListType(listType: String): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE list_type = :listType ORDER BY display_order ASC")
    suspend fun getByListType(listType: String): List<MovieEntity>

    @Query("SELECT COUNT(*) FROM movies WHERE list_type = :listType")
    suspend fun countByListType(listType: String): Int

    @Upsert
    suspend fun upsertAll(movies: List<MovieEntity>)

    @Query("DELETE FROM movies WHERE list_type = :listType")
    suspend fun deleteByListType(listType: String)

    @Transaction
    suspend fun replaceListType(listType: String, movies: List<MovieEntity>) {
        deleteByListType(listType)
        upsertAll(movies)
    }
}
