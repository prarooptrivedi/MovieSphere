package com.praropp.moviesphere.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "movies", primaryKeys = ["id", "list_type"])
data class MovieEntity(
    @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "list_type") val listType: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "backdrop_path") val backdropPath: String?,
    @ColumnInfo(name = "poster_path") val posterPath: String?,
    @ColumnInfo(name = "overview") val overview: String,
    @ColumnInfo(name = "release_date") val releaseDate: String,
    @ColumnInfo(name = "vote_average") val voteAverage: Double,
    @ColumnInfo(name = "genre_ids") val genreIds: List<Int>,
    @ColumnInfo(name = "display_order") val displayOrder: Int,
    @ColumnInfo(name = "cached_at") val cachedAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val LIST_TYPE_POPULAR = "popular"
        const val LIST_TYPE_UPCOMING = "upcoming"
        const val LIST_TYPE_TOP_RATED = "top_rated"
    }
}
