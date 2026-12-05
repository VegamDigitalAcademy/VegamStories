package com.vegamstories.app.di

import com.vegamstories.app.BuildConfig
import com.vegamstories.app.data.remote.api.LeaderboardApi
import com.vegamstories.app.data.remote.datasource.FakeLeaderboardRemoteDataSource
import com.vegamstories.app.data.remote.datasource.LeaderboardRemoteDataSource
import com.vegamstories.app.data.remote.datasource.NetworkLeaderboardRemoteDataSource
import com.vegamstories.app.data.repository.LeaderboardRepositoryImpl
import com.vegamstories.app.data.settings.StreakRepositoryImpl
import com.vegamstories.app.data.settings.SystemToday
import com.vegamstories.app.data.settings.Today
import com.vegamstories.app.domain.repository.LeaderboardRepository
import com.vegamstories.app.domain.repository.StreakRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Provider
import javax.inject.Singleton

/** The reading streak and its leaderboard. */
@Module
@InstallIn(SingletonComponent::class)
abstract class StreakModule {
    @Binds
    abstract fun bindStreakRepository(impl: StreakRepositoryImpl): StreakRepository

    @Binds
    abstract fun bindToday(impl: SystemToday): Today

    @Binds
    abstract fun bindLeaderboardRepository(impl: LeaderboardRepositoryImpl): LeaderboardRepository

    companion object {
        @Provides
        @Singleton
        fun provideLeaderboardApi(retrofit: Retrofit): LeaderboardApi = retrofit.create(LeaderboardApi::class.java)

        /** Sample readers when there are no Supabase keys, like the other data sources. */
        @Provides
        fun provideLeaderboardRemoteDataSource(
            fake: Provider<FakeLeaderboardRemoteDataSource>,
            network: Provider<NetworkLeaderboardRemoteDataSource>,
        ): LeaderboardRemoteDataSource = if (BuildConfig.USE_FAKE_BACKEND) fake.get() else network.get()
    }
}
