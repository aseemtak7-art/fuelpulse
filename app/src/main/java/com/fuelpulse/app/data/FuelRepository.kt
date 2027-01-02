package com.fuelpulse.app.data

import android.content.Context
import com.fuelpulse.app.data.local.FuelLogEntity
import com.fuelpulse.app.data.local.FuelPulseDatabase
import com.fuelpulse.app.data.local.ServiceLogEntity
import com.fuelpulse.app.data.local.TripLogEntity
import com.fuelpulse.app.data.local.VehicleEntity
import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.model.ServiceLog
import com.fuelpulse.app.model.TripLog
import com.fuelpulse.app.model.Vehicle
import com.fuelpulse.app.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

class FuelRepository(context: Context) {
    private val db = FuelPulseDatabase.getInstance(context)
    private val vehicleDao = db.vehicleDao()
    private val fuelDao = db.fuelLogDao()
    private val serviceDao = db.serviceLogDao()
    private val tripDao = db.tripLogDao()

    private val prefs = context.getSharedPreferences("fuelpulse_prefs", Context.MODE_PRIVATE)

    val vehiclesFlow: Flow<List<Vehicle>> = vehicleDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val entriesFlow: Flow<List<FillUpEntry>> = fuelDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val serviceLogsFlow: Flow<List<ServiceLog>> = serviceDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val tripsFlow: Flow<List<TripLog>> = tripDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() {
        FuelPulseDatabase.seedDefaults(db)
    }

    suspend fun upsertVehicle(vehicle: Vehicle) {
        vehicleDao.upsert(vehicle.toEntity())
    }

    suspend fun updateVehicle(vehicle: Vehicle) {
        val currentDbOdo = vehicleDao.getById(vehicle.id)?.currentOdometerKm ?: vehicle.currentOdometerKm
        vehicleDao.update(
            vehicle.toEntity().copy(
                currentOdometerKm = maxOf(currentDbOdo, vehicle.currentOdometerKm)
            )
        )
    }

    suspend fun deleteVehicle(vehicleId: String) {
        vehicleDao.deleteById(vehicleId)
    }

    suspend fun updateOdometer(vehicleId: String, odometerKm: Double) {
        vehicleDao.updateOdometer(vehicleId, odometerKm)
    }

    suspend fun updateManualMileage(vehicleId: String, mileageKmpl: Double?) {
        vehicleDao.updateManualMileage(vehicleId, mileageKmpl)
    }

    suspend fun upsertFuelLog(entry: FillUpEntry) {
        fuelDao.upsert(entry.toEntity())
        val existingVehicle = vehicleDao.getById(entry.vehicleId) ?: return
        val newOdo = maxOf(existingVehicle.currentOdometerKm, entry.odometerKm)
        val newRate = if (entry.pricePerLiter in 20.0..500.0) entry.pricePerLiter else existingVehicle.defaultPricePerLiter
        if (newOdo != existingVehicle.currentOdometerKm || newRate != existingVehicle.defaultPricePerLiter) {
            vehicleDao.update(
                existingVehicle.copy(
                    currentOdometerKm = newOdo,
                    defaultPricePerLiter = newRate
                )
            )
        }
    }

    suspend fun deleteFuelLog(id: String) {
        fuelDao.deleteById(id)
    }

    suspend fun clearFuelLogsForVehicle(vehicleId: String) {
        fuelDao.deleteForVehicle(vehicleId)
    }

    suspend fun upsertServiceLog(service: ServiceLog) {
        serviceDao.upsert(service.toEntity())
        val current = vehicleDao.getById(service.vehicleId)?.currentOdometerKm ?: 0.0
        if (service.odometerKm > current) {
            vehicleDao.updateOdometer(service.vehicleId, service.odometerKm)
        }
    }

    suspend fun deleteServiceLog(id: String) {
        serviceDao.deleteById(id)
    }

    suspend fun deleteTripLog(id: String) {
        tripDao.deleteById(id)
    }

    suspend fun clearSeedData() {
        fuelDao.deleteSeedEntries()
        serviceDao.deleteSeedEntries()
    }

    // Synchronous helpers for BroadcastReceiver / Service contexts
    fun loadVehicles(): List<Vehicle> = runBlocking {
        FuelPulseDatabase.seedDefaults(db)
        vehicleDao.getAll().map { it.toDomain() }
    }

    fun loadEntries(): List<FillUpEntry> = runBlocking {
        fuelDao.getAll().map { it.toDomain() }
    }

    fun loadServiceLogs(): List<ServiceLog> = runBlocking {
        serviceDao.getAll().map { it.toDomain() }
    }

    fun loadTrips(): List<TripLog> = runBlocking {
        tripDao.getAll().map { it.toDomain() }
    }

    fun loadManualOdometer(vehicleId: String): Double? = runBlocking {
        vehicleDao.getById(vehicleId)?.currentOdometerKm
    }

    fun incrementOdometer(vehicleId: String, deltaKm: Double): Double = runBlocking {
        if (deltaKm > 0.0) {
            vehicleDao.incrementOdometer(vehicleId, deltaKm)
        }
        vehicleDao.getById(vehicleId)?.currentOdometerKm ?: 0.0
    }

    fun rollbackOdometer(vehicleId: String, deltaKm: Double): Double = runBlocking {
        if (deltaKm > 0.0) {
            vehicleDao.decrementOdometerClamped(vehicleId, deltaKm)
        }
        vehicleDao.getById(vehicleId)?.currentOdometerKm ?: 0.0
    }

    fun saveTripAndFlushRemainingOdometer(trip: TripLog, remainingDeltaKm: Double): Double = runBlocking {
        tripDao.upsert(trip.toEntity())
        if (remainingDeltaKm > 0.0) {
            vehicleDao.incrementOdometer(trip.vehicleId, remainingDeltaKm)
        }
        vehicleDao.getById(trip.vehicleId)?.currentOdometerKm ?: 0.0
    }

    fun appendTripAndAdvanceOdometer(trip: TripLog): Double =
        saveTripAndFlushRemainingOdometer(trip, trip.distanceKm)

    fun loadActiveVehicleId(): String? = prefs.getString(KEY_ACTIVE_VEHICLE, null)

    fun saveActiveVehicleId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_VEHICLE, id).apply()
    }

    fun isRemindersEnabled(): Boolean = prefs.getBoolean(KEY_REMINDERS, true)

    fun setRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDERS, enabled).apply()
    }

    fun isHinglish(): Boolean = prefs.getBoolean(KEY_HINGLISH, true)

    fun setHinglish(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HINGLISH, enabled).apply()
    }

    fun isAutoTrackingEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_TRACKING, false)

    fun setAutoTrackingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_TRACKING, enabled).apply()
    }

    private fun VehicleEntity.toDomain() = Vehicle(
        id = id,
        name = name,
        type = runCatching { VehicleType.valueOf(type) }.getOrDefault(VehicleType.BIKE),
        tankCapacityLiters = tankCapacityLiters,
        reserveWarningLiters = reserveWarningLiters,
        defaultPricePerLiter = defaultPricePerLiter,
        estimatedDailyKm = estimatedDailyKm,
        fallbackMileageKmpl = fallbackMileageKmpl,
        serviceIntervalKm = serviceIntervalKm,
        serviceIntervalMonths = serviceIntervalMonths,
        currentOdometerKm = currentOdometerKm,
        reserveWarningKm = reserveWarningKm,
        manualMileageKmpl = manualMileageKmpl
    )

    private fun Vehicle.toEntity() = VehicleEntity(
        id = id,
        name = name,
        type = type.name,
        tankCapacityLiters = tankCapacityLiters,
        reserveWarningLiters = reserveWarningLiters,
        defaultPricePerLiter = defaultPricePerLiter,
        estimatedDailyKm = estimatedDailyKm,
        fallbackMileageKmpl = fallbackMileageKmpl,
        serviceIntervalKm = serviceIntervalKm,
        serviceIntervalMonths = serviceIntervalMonths,
        currentOdometerKm = currentOdometerKm,
        reserveWarningKm = reserveWarningKm,
        manualMileageKmpl = manualMileageKmpl
    )

    private fun FuelLogEntity.toDomain() = FillUpEntry(
        id = id,
        vehicleId = vehicleId,
        timestampMs = timestampMs,
        odometerKm = odometerKm,
        liters = liters,
        pricePerLiter = if (liters > 0.0) totalPriceInr / liters else 0.0,
        isFullTank = isFullTank,
        note = note
    )

    private fun FillUpEntry.toEntity() = FuelLogEntity(
        id = id,
        vehicleId = vehicleId,
        timestampMs = timestampMs,
        odometerKm = odometerKm,
        liters = liters,
        totalPriceInr = totalCost,
        isFullTank = isFullTank,
        note = note
    )

    private fun ServiceLogEntity.toDomain() = ServiceLog(
        id = id,
        vehicleId = vehicleId,
        timestampMs = timestampMs,
        odometerKm = odometerKm,
        costInr = costInr,
        notes = notes
    )

    private fun ServiceLog.toEntity() = ServiceLogEntity(
        id = id,
        vehicleId = vehicleId,
        timestampMs = timestampMs,
        odometerKm = odometerKm,
        costInr = costInr,
        notes = notes
    )

    private fun TripLogEntity.toDomain() = TripLog(
        id = id,
        vehicleId = vehicleId,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        distanceKm = distanceKm,
        maxSpeedKmh = maxSpeedKmh,
        avgSpeedKmh = avgSpeedKmh,
        autoDetected = autoDetected
    )

    private fun TripLog.toEntity() = TripLogEntity(
        id = id,
        vehicleId = vehicleId,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        distanceKm = distanceKm,
        maxSpeedKmh = maxSpeedKmh,
        avgSpeedKmh = avgSpeedKmh,
        autoDetected = autoDetected
    )

    companion object {
        private const val KEY_ACTIVE_VEHICLE = "active_vehicle_id"
        private const val KEY_REMINDERS = "reminders_enabled"
        private const val KEY_HINGLISH = "hinglish_enabled"
        private const val KEY_AUTO_TRACKING = "auto_tracking_enabled"
    }
}
