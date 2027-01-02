package com.fuelpulse.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // BIKE, SCOOTER, CAR
    val tankCapacityLiters: Double,
    val reserveWarningLiters: Double,
    val defaultPricePerLiter: Double,
    val estimatedDailyKm: Double,
    val fallbackMileageKmpl: Double,
    val serviceIntervalKm: Double,
    val serviceIntervalMonths: Int,
    val currentOdometerKm: Double = 0.0,
    val reserveWarningKm: Double = 10.0,
    val manualMileageKmpl: Double? = null
)

@Entity(
    tableName = "fuel_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class FuelLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val timestampMs: Long,
    val odometerKm: Double,
    val liters: Double,
    val totalPriceInr: Double,
    val isFullTank: Boolean,
    val note: String = ""
)

@Entity(
    tableName = "service_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class ServiceLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val timestampMs: Long,
    val odometerKm: Double,
    val costInr: Double,
    val notes: String = ""
)

@Entity(
    tableName = "trip_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class TripLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val distanceKm: Double,
    val maxSpeedKmh: Double,
    val avgSpeedKmh: Double,
    val autoDetected: Boolean = true
)
