package com.simpleenergy.vehicledashboard.di

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import com.simpleenergy.vehicledashboard.data.local.VehicleDao
import com.simpleenergy.vehicledashboard.data.local.VehicleDatabase
import com.simpleenergy.vehicledashboard.data.remote.MockApiConfig
import com.simpleenergy.vehicledashboard.data.remote.MockVehicleServerInterceptor
import com.simpleenergy.vehicledashboard.data.remote.RetrofitVehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.data.remote.VehicleApi
import com.simpleenergy.vehicledashboard.data.remote.VehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.data.remote.createVehicleApi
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
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindVehicleRepository(impl: VehicleRepositoryImpl): VehicleRepository

    @Binds
    abstract fun bindRemoteDataSource(impl: RetrofitVehicleRemoteDataSource): VehicleRemoteDataSource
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
    // For a real server, drop the mock interceptor and change the base URL in VehicleApi.
    // To try a particular state, change the MockApiConfig rates here (see README).
    @Provides
    @Singleton
    fun provideVehicleApi(@ApplicationContext context: Context): VehicleApi {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val mockServer = MockVehicleServerInterceptor(
            config = MockApiConfig(),
            random = Random.Default,
            clock = Clock.systemUTC(),
            isOnline = { connectivity.hasInternet() },
        )
        return createVehicleApi(OkHttpClient.Builder().addInterceptor(mockServer).build())
    }

    private fun ConnectivityManager.hasInternet(): Boolean =
        getNetworkCapabilities(activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
