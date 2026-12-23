package com.example.gitayatharoop.core.di

import com.example.gitayatharoop.data.repository.GitaRepositoryImpl
import com.example.gitayatharoop.domain.repository.GitaRepository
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
    abstract fun bindGitaRepository(
        gitaRepositoryImpl: GitaRepositoryImpl
    ): GitaRepository
}
