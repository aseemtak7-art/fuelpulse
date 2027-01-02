package com.fuelpulse.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY rowid ASC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY rowid ASC")
    suspend fun getAll(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VehicleEntity?

    // True SQLite UPSERT (never DELETE+INSERT), so ForeignKey CASCADE will not wipe fuel/service/trip logs.
    @Upsert
    suspend fun upsert(vehicle: VehicleEntity)

    @Upsert
    suspend fun upsertAll(vehicles: List<VehicleEntity>)

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET currentOdometerKm = :odometerKm WHERE id = :vehicleId")
    suspend fun updateOdometer(vehicleId: String, odometerKm: Double)

    @Query("UPDATE vehicles SET manualMileageKmpl = :mileageKmpl, fallbackMileageKmpl = COALESCE(:mileageKmpl, fallbackMileageKmpl) WHERE id = :vehicleId")
    suspend fun updateManualMileage(vehicleId: String, mileageKmpl: Double?)

    @Query("UPDATE vehicles SET currentOdometerKm = currentOdometerKm + :deltaKm WHERE id = :vehicleId")
    suspend fun incrementOdometer(vehicleId: String, deltaKm: Double)

    @Query("UPDATE vehicles SET currentOdometerKm = CASE WHEN currentOdometerKm - :deltaKm < 0 THEN 0 ELSE currentOdometerKm - :deltaKm END WHERE id = :vehicleId")
    suspend fun decrementOdometerClamped(vehicleId: String, deltaKm: Double)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun count(): Int
}

@Dao
interface FuelLogDao {
    @Query("SELECT * FROM fuel_logs ORDER BY odometerKm DESC, timestampMs DESC")
    fun observeAll(): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs ORDER BY odometerKm ASC, timestampMs ASC")
    suspend fun getAll(): List<FuelLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: FuelLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<FuelLogEntity>)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM fuel_logs WHERE vehicleId = :vehicleId")
    suspend fun deleteForVehicle(vehicleId: String)

    @Query("DELETE FROM fuel_logs WHERE id LIKE 'seed_%'")
    suspend fun deleteSeedEntries()
}

@Dao
interface ServiceLogDao {
    @Query("SELECT * FROM service_logs ORDER BY timestampMs DESC, odometerKm DESC")
    fun observeAll(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs ORDER BY timestampMs DESC, odometerKm DESC")
    suspend fun getAll(): List<ServiceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ServiceLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<ServiceLogEntity>)

    @Query("DELETE FROM service_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM service_logs WHERE vehicleId = :vehicleId")
    suspend fun deleteForVehicle(vehicleId: String)

    @Query("DELETE FROM service_logs WHERE id LIKE 'seed_%'")
    suspend fun deleteSeedEntries()
}

@Dao
interface TripLogDao {
    @Query("SELECT * FROM trip_logs ORDER BY endTimeMs DESC")
    fun observeAll(): Flow<List<TripLogEntity>>

    @Query("SELECT * FROM trip_logs ORDER BY endTimeMs DESC")
    suspend fun getAll(): List<TripLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(trip: TripLogEntity)

    @Query("DELETE FROM trip_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM trip_logs WHERE vehicleId = :vehicleId")
    suspend fun deleteForVehicle(vehicleId: String)
}
