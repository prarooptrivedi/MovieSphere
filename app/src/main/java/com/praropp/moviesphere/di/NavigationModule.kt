package com.praropp.moviesphere.di

import com.praropp.moviesphere.data.repository.NavigationRepositoryImpl
import com.praropp.moviesphere.domain.repository.NavigationRepository
import com.praropp.moviesphere.domain.usecase.navigation.GetCurrentRouteUseCase
import com.praropp.moviesphere.domain.usecase.navigation.GetNavigationItemsUseCase
import com.praropp.moviesphere.domain.usecase.navigation.UpdateCurrentRouteUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NavigationModule {

    @Provides
    @Singleton
    fun provideNavigationRepository(): NavigationRepository {
        return NavigationRepositoryImpl()
    }

    @Provides
    fun provideGetNavigationItemsUseCase(
        repository: NavigationRepository
    ): GetNavigationItemsUseCase {
        return GetNavigationItemsUseCase(repository)
    }

    @Provides
    fun provideUpdateCurrentRouteUseCase(
        repository: NavigationRepository
    ): UpdateCurrentRouteUseCase {
        return UpdateCurrentRouteUseCase(repository)
    }

    @Provides
    fun provideGetCurrentRouteUseCase(
        repository: NavigationRepository
    ): GetCurrentRouteUseCase {
        return GetCurrentRouteUseCase(repository)
    }
}
