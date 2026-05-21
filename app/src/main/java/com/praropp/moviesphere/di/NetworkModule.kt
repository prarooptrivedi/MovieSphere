package com.praropp.moviesphere.di

import com.praropp.moviesphere.BuildConfig
import com.praropp.moviesphere.data.remote.api.PexelsApiService
import com.praropp.moviesphere.data.remote.api.TmdbApiService
import com.praropp.moviesphere.data.remote.interceptor.AuthInterceptor
import com.praropp.moviesphere.data.remote.interceptor.NetworkMonitorInterceptor
import com.praropp.moviesphere.data.remote.interceptor.PexelsAuthInterceptor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            // BODY level can crash with "gzip finished without exhausting source"
            // when a server returns a gzip stream with trailing bytes (okhttp/okio #3771).
            level = if (BuildConfig.DEBUG)
                HttpLoggingInterceptor.Level.HEADERS
            else
                HttpLoggingInterceptor.Level.NONE
        }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        networkMonitorInterceptor: NetworkMonitorInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(networkMonitorInterceptor)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.TMDB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    @Provides
    @Singleton
    fun provideTmdbApiService(retrofit: Retrofit): TmdbApiService =
        retrofit.create(TmdbApiService::class.java)

    // ── Pexels ───────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("pexels")
    fun providePexelsOkHttpClient(
        networkMonitorInterceptor: NetworkMonitorInterceptor,
        pexelsAuthInterceptor: PexelsAuthInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(networkMonitorInterceptor)
        .addInterceptor(pexelsAuthInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @Named("pexels")
    fun providePexelsRetrofit(
        @Named("pexels") okHttpClient: OkHttpClient,
        moshi: Moshi,
    ): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.pexels.com/videos/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    @Provides
    @Singleton
    fun providePexelsApiService(@Named("pexels") retrofit: Retrofit): PexelsApiService =
        retrofit.create(PexelsApiService::class.java)

    // ── Downloads ────────────────────────────────────────────────────────────
    // Plain client with no API auth headers and generous timeouts for streaming
    // large video bodies. Used by DownloadVideoWorker.
    // Why no logging interceptor: BODY-level logging eats entire MP4 bodies in
    // memory, and HEADERS-level adds nothing useful for binary downloads.
    @Provides
    @Singleton
    @Named("download")
    fun provideDownloadOkHttpClient(
        networkMonitorInterceptor: NetworkMonitorInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(networkMonitorInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        // readTimeout applies to each read() call, not the total transfer, but
        // a slow CDN can still trip it on a stalled socket. 60s is a safe ceiling.
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS) // 0 = no overall call timeout
        .retryOnConnectionFailure(true)
        .build()
}
