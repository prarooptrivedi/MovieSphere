package com.praropp.moviesphere.di

import com.praropp.moviesphere.data.repository.AuthRepositoryImpl
import com.praropp.moviesphere.data.repository.ClipsRepositoryImpl
import com.praropp.moviesphere.data.repository.DownloadRepositoryImpl
import com.praropp.moviesphere.data.repository.MovieRepositoryImpl
import com.praropp.moviesphere.domain.repository.AuthRepository
import com.praropp.moviesphere.domain.repository.ClipsRepository
import com.praropp.moviesphere.domain.repository.DownloadRepository
import com.praropp.moviesphere.domain.repository.MovieRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindMovieRepository(impl: MovieRepositoryImpl): MovieRepository

    @Binds
    @Singleton
    abstract fun bindClipsRepository(impl: ClipsRepositoryImpl): ClipsRepository

    @Binds
    @Singleton
    abstract fun bindDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository
}
