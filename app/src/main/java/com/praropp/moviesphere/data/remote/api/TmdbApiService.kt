package com.praropp.moviesphere.data.remote.api

import com.praropp.moviesphere.data.remote.dto.CreditsResponseDto
import com.praropp.moviesphere.data.remote.dto.MovieDetailsDto
import com.praropp.moviesphere.data.remote.dto.MovieListResponseDto
import com.praropp.moviesphere.data.remote.dto.TranslationsResponseDto
import com.praropp.moviesphere.data.remote.dto.VideosResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {

    // ── Discovery ────────────────────────────────────────────────────────
    @GET("movie/popular")
    suspend fun getPopularMovies(@Query("page") page: Int = 1): MovieListResponseDto

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(@Query("page") page: Int = 1): MovieListResponseDto

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(@Query("page") page: Int = 1): MovieListResponseDto

    @GET("movie/upcoming")
    suspend fun getUpcomingMovies(@Query("page") page: Int = 1): MovieListResponseDto

    // ── Search ────────────────────────────────────────────────────────────
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page")  page: Int = 1,
    ): MovieListResponseDto

    // ── Trending ──────────────────────────────────────────────────────────
    @GET("trending/movie/{time_window}")
    suspend fun getTrendingMovies(
        @Path("time_window") timeWindow: String = "day",
    ): MovieListResponseDto

    // ── Detail ────────────────────────────────────────────────────────────
    @GET("movie/{movieId}/similar")
    suspend fun getSimilarMovies(
        @Path("movieId") movieId: Int,
        @Query("page") page: Int = 1,
    ): MovieListResponseDto

    @GET("movie/{movieId}/credits")
    suspend fun getMovieCredits(
        @Path("movieId") movieId: Int,
    ): CreditsResponseDto

    @GET("movie/{movieId}")
    suspend fun getMovieDetails(
        @Path("movieId") movieId: Int,
    ): MovieDetailsDto

    @GET("movie/{movieId}/translations")
    suspend fun getMovieTranslations(
        @Path("movieId") movieId: Int,
    ): TranslationsResponseDto

    @GET("movie/{movieId}/videos")
    suspend fun getMovieVideos(
        @Path("movieId") movieId: Int,
    ): VideosResponseDto
}
