package com.praropp.moviesphere.data.remote.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PexelsAuthInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain.request().newBuilder()
                .addHeader("Authorization", PEXELS_API_KEY)
                .build()
        )

    private companion object {
        const val PEXELS_API_KEY = "2J7rYqeqav5XTRPaTTEOU77H7p8goDQKuFJ3IApbCrP9l3W0k5IVltQT"
    }
}
