package com.praropp.moviesphere.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {

    // ── Discovery ────────────────────────────────────────────────────────
    @GET("movie/popular")
    suspend fun getPopularMovies(@Query("page") page: Int = 1): retrofit2.Response<Any>

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(@Query("page") page: Int = 1): retrofit2.Response<Any>

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(@Query("page") page: Int = 1): retrofit2.Response<Any>

    @GET("movie/upcoming")
    suspend fun getUpcomingMovies(@Query("page") page: Int = 1): retrofit2.Response<Any>

    // ── Detail ────────────────────────────────────────────────────────────
    @GET("movie/{movie_id}")
    suspend fun getMovieDetail(@Path("movie_id") movieId: Int): retrofit2.Response<Any>

    // ── Search ────────────────────────────────────────────────────────────
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page")  page: Int = 1,
    ): retrofit2.Response<Any>

    // ── Trending ──────────────────────────────────────────────────────────
    @GET("trending/movie/{time_window}")
    suspend fun getTrendingMovies(
        @Path("time_window") timeWindow: String = "day",
    ): retrofit2.Response<Any>

    // ── Genres ────────────────────────────────────────────────────────────
    @GET("genre/movie/list")
    suspend fun getGenres(): retrofit2.Response<Any>
}
