package com.simpleenergy.vehicledashboard.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY position")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observeById(id: String): Flow<VehicleEntity?>

    @Query("SELECT position FROM vehicles WHERE id = :id")
    suspend fun positionOf(id: String): Int?

    @Upsert
    suspend fun upsert(vehicle: VehicleEntity)

    @Insert
    suspend fun insertAll(vehicles: List<VehicleEntity>)

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun delete(id: String)

    /** One transaction, so observers never see the table half empty. */
    @Transaction
    suspend fun replaceAll(vehicles: List<VehicleEntity>) {
        deleteAll()
        insertAll(vehicles)
    }
}
