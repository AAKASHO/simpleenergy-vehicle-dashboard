package com.simpleenergy.vehicledashboard.di

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import com.simpleenergy.vehicledashboard.data.local.VehicleDao
import com.simpleenergy.vehicledashboard.data.local.VehicleDatabase
import com.simpleenergy.vehicledashboard.data.remote.FakeApiConfig
import com.simpleenergy.vehicledashboard.data.remote.FakeVehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.data.remote.VehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.data.repository.VehicleRepositoryImpl
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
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
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VehicleDatabase =
        Room.databaseBuilder(context, VehicleDatabase::class.java, "vehicles.db").build()

    @Provides
    fun provideVehicleDao(database: VehicleDatabase): VehicleDao = database.vehicleDao()
}

@Module
@InstallIn(SingletonComponent::class)
object RemoteModule {
    // To try a particular state, change the FakeApiConfig rates here (see README).
    @Provides
    @Singleton
    fun provideRemoteDataSource(@ApplicationContext context: Context): VehicleRemoteDataSource {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        return FakeVehicleRemoteDataSource(
            config = FakeApiConfig(),
            random = Random.Default,
            clock = Clock.systemUTC(),
            isOnline = { connectivity.hasInternet() },
        )
    }

    private fun ConnectivityManager.hasInternet(): Boolean =
        getNetworkCapabilities(activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
