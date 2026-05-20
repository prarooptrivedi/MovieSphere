package com.praropp.moviesphere.data.remote.interceptor

import com.praropp.moviesphere.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer ${BuildConfig.TMDB_READ_TOKEN}")
            .addHeader("accept", "application/json")
            // Disable transparent gzip: some TMDB responses contain a multi-member
            // gzip stream that okio's GzipSource can't decode ("gzip finished
            // without exhausting source"), causing a fatal IOException during
            // Moshi parsing on the OkHttp dispatcher thread.
            .addHeader("Accept-Encoding", "identity")
            .build()
        return chain.proceed(request)
    }
}
