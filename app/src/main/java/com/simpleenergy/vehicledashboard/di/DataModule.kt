package com.simpleenergy.vehicledashboard.di

import com.simpleenergy.vehicledashboard.data.remote.FakeApiConfig
import com.simpleenergy.vehicledashboard.data.remote.FakeVehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.data.remote.VehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.data.repository.VehicleRepositoryImpl
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlin.random.Random

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindVehicleRepository(impl: VehicleRepositoryImpl): VehicleRepository
}

@Module
@InstallIn(SingletonComponent::class)
object RemoteModule {
    // To try a particular state, change the FakeApiConfig rates here (see README).
    @Provides
    @Singleton
    fun provideRemoteDataSource(): VehicleRemoteDataSource =
        FakeVehicleRemoteDataSource(FakeApiConfig(), Random.Default, Clock.systemUTC())
}
