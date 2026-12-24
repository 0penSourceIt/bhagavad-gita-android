package io.github.opensourceit.bhagavadgita.core.di

import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import io.github.opensourceit.bhagavadgita.domain.repository.GitaRepository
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
