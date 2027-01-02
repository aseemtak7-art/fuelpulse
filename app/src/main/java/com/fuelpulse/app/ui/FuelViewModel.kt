package com.fuelpulse.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fuelpulse.app.data.FuelRepository
import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.ServiceLog
import com.fuelpulse.app.model.TripLog
import com.fuelpulse.app.model.Vehicle
import com.fuelpulse.app.model.VehicleAnalytics
import com.fuelpulse.app.model.VehiclePresets
import com.fuelpulse.app.model.VehicleType
import com.fuelpulse.app.notifications.RefuelReminderScheduler
import com.fuelpulse.app.tracking.AutoRideTrackerService
import com.fuelpulse.app.update.AppUpdateInfo
import com.fuelpulse.app.update.AppUpdateManager
import com.fuelpulse.app.update.UpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

data class FuelUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val activeVehicleId: String = "",
    val analytics: VehicleAnalytics = placeholderAnalytics(),
    val tripsForActiveVehicle: List<TripLog> = emptyList(),
    val serviceLogsForActiveVehicle: List<ServiceLog> = emptyList(),
    val remindersEnabled: Boolean = true,
    val hinglish: Boolean = true,
    val autoTrackingEnabled: Boolean = false,
    val hasSampleData: Boolean = false
)

private fun placeholderAnalytics(): VehicleAnalytics {
    val p = VehiclePresets.all.first()
    val v = Vehicle(
        id = "loading",
        name = p.name,
        type = p.type,
        tankCapacityLiters = p.tankCapacityLiters,
        reserveWarningLiters = p.reserveWarningLiters,
        defaultPricePerLiter = 104.2,
        estimatedDailyKm = 22.0,
        fallbackMileageKmpl = p.fallbackMileageKmpl,
        serviceIntervalKm = p.serviceIntervalKm,
        serviceIntervalMonths = p.serviceIntervalMonths,
        reserveWarningKm = p.reserveWarningKm
    )
    return FuelCalculator.analyze(v, emptyList(), 0.0, emptyList(), emptyList())
}

class FuelViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = FuelRepository(application)
    private val updater = AppUpdateManager(application, viewModelScope)

    val currentVersionName: String get() = updater.currentVersionName
    val updateState: StateFlow<UpdateUiState> = updater.state
    val showUpdateDialog: StateFlow<Boolean> = updater.showDialog

    private val activeVehicleIdFlow = MutableStateFlow(repo.loadActiveVehicleId().orEmpty())
    private val remindersFlow = MutableStateFlow(repo.isRemindersEnabled())
    private val hinglishFlow = MutableStateFlow(repo.isHinglish())
    private val autoTrackingFlow = MutableStateFlow(repo.isAutoTrackingEnabled())

    private data class SettingsTuple(
        val activeId: String,
        val reminders: Boolean,
        val hinglish: Boolean,
        val autoTracking: Boolean
    )

    private data class DbSnapshot(
        val vehicles: List<Vehicle>,
        val entries: List<FillUpEntry>,
        val services: List<ServiceLog>,
        val trips: List<TripLog>
    )

    private val settingsFlow = combine(
        activeVehicleIdFlow,
        remindersFlow,
        hinglishFlow,
        autoTrackingFlow
    ) { activeId, reminders, hinglish, autoTracking ->
        SettingsTuple(activeId, reminders, hinglish, autoTracking)
    }

    private val dbFlow = combine(
        repo.vehiclesFlow,
        repo.entriesFlow,
        repo.serviceLogsFlow,
        repo.tripsFlow
    ) { vehicles, entries, services, trips ->
        DbSnapshot(vehicles, entries, services, trips)
    }

    val uiState: StateFlow<FuelUiState> = combine(dbFlow, settingsFlow) { db, settings ->
        if (db.vehicles.isEmpty()) {
            FuelUiState(
                remindersEnabled = settings.reminders,
                hinglish = settings.hinglish,
                autoTrackingEnabled = settings.autoTracking
            )
        } else {
            val activeVehicle = db.vehicles.firstOrNull { it.id == settings.activeId } ?: db.vehicles.first()
            val analytics = FuelCalculator.analyze(
                vehicle = activeVehicle,
                entries = db.entries,
                manualOdometerKm = activeVehicle.currentOdometerKm,
                trips = db.trips,
                serviceLogs = db.services
            )
            RefuelReminderScheduler.scheduleForAnalytics(
                getApplication(),
                analytics,
                settings.reminders,
                settings.hinglish
            )
            FuelUiState(
                vehicles = db.vehicles,
                activeVehicleId = activeVehicle.id,
                analytics = analytics,
                tripsForActiveVehicle = db.trips.filter { it.vehicleId == activeVehicle.id },
                serviceLogsForActiveVehicle = db.services.filter { it.vehicleId == activeVehicle.id },
                remindersEnabled = settings.reminders,
                hinglish = settings.hinglish,
                autoTrackingEnabled = settings.autoTracking,
                hasSampleData = db.entries.any { it.id.startsWith("seed_") } || db.services.any { it.id.startsWith("seed_") }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FuelUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.ensureSeeded()
        }
        updater.maybeAutoCheck()
    }

    fun checkForUpdatesManual() {
        updater.checkForUpdates(manual = true, hinglish = uiState.value.hinglish)
    }

    fun openUpdateDialog() = updater.openUpdateDialog()
    fun dismissUpdateDialog() = updater.dismissDialog()
    fun startUpdateDownload(info: AppUpdateInfo) = updater.startDownload(info, uiState.value.hinglish)
    fun cancelUpdateDownload() = updater.cancelDownload()
    fun canInstallPackages(): Boolean = updater.canRequestPackageInstalls()
    fun openUnknownSourcesSettings(hostContext: Context) = updater.openUnknownSourcesSettings(hostContext)
    fun launchUpdateInstaller(hostContext: Context, apkFile: File): Boolean = updater.launchInstaller(hostContext, apkFile)

    fun selectVehicle(id: String) {
        activeVehicleIdFlow.value = id
        repo.saveActiveVehicleId(id)
    }

    fun addFillUp(
        timestampMs: Long,
        odometerKm: Double,
        liters: Double,
        totalPriceInr: Double,
        isFullTank: Boolean,
        note: String
    ) {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        val pricePerL = if (liters > 0.0) totalPriceInr / liters else 0.0
        val entry = FillUpEntry(
            id = "fill_${System.currentTimeMillis()}",
            vehicleId = activeId,
            timestampMs = timestampMs,
            odometerKm = odometerKm,
            liters = liters,
            pricePerLiter = pricePerL,
            isFullTank = isFullTank,
            note = note.trim()
        )
        viewModelScope.launch(Dispatchers.IO) { repo.upsertFuelLog(entry) }
    }

    fun updateFillUp(
        entryId: String,
        timestampMs: Long,
        odometerKm: Double,
        liters: Double,
        totalPriceInr: Double,
        isFullTank: Boolean,
        note: String
    ) {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        val pricePerL = if (liters > 0.0) totalPriceInr / liters else 0.0
        val updated = FillUpEntry(
            id = entryId,
            vehicleId = activeId,
            timestampMs = timestampMs,
            odometerKm = odometerKm,
            liters = liters,
            pricePerLiter = pricePerL,
            isFullTank = isFullTank,
            note = note.trim()
        )
        viewModelScope.launch(Dispatchers.IO) { repo.upsertFuelLog(updated) }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch(Dispatchers.IO) { repo.deleteFuelLog(entryId) }
    }

    fun addServiceLog(timestampMs: Long, odometerKm: Double, costInr: Double, notes: String) {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        val log = ServiceLog(
            id = "svc_${System.currentTimeMillis()}",
            vehicleId = activeId,
            timestampMs = timestampMs,
            odometerKm = odometerKm,
            costInr = costInr,
            notes = notes.trim()
        )
        viewModelScope.launch(Dispatchers.IO) { repo.upsertServiceLog(log) }
    }

    fun updateServiceLog(id: String, timestampMs: Long, odometerKm: Double, costInr: Double, notes: String) {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        val log = ServiceLog(
            id = id,
            vehicleId = activeId,
            timestampMs = timestampMs,
            odometerKm = odometerKm,
            costInr = costInr,
            notes = notes.trim()
        )
        viewModelScope.launch(Dispatchers.IO) { repo.upsertServiceLog(log) }
    }

    fun deleteServiceLog(id: String) {
        viewModelScope.launch(Dispatchers.IO) { repo.deleteServiceLog(id) }
    }

    fun deleteTrip(tripId: String) {
        viewModelScope.launch(Dispatchers.IO) { repo.deleteTripLog(tripId) }
    }

    fun updateCurrentOdometer(odometerKm: Double) {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateOdometer(activeId, odometerKm)
        }
    }

    fun updateManualMileage(mileageKmpl: Double?) {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        val safeMileage = mileageKmpl?.coerceIn(3.0, 150.0)
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateManualMileage(activeId, safeMileage)
        }
    }

    fun addVehicle(
        name: String,
        type: VehicleType,
        tankCapacity: Double,
        reserveWarningKm: Double,
        dailyKm: Double,
        pricePerLiter: Double,
        serviceIntervalKm: Double,
        serviceIntervalMonths: Int,
        fallbackMileage: Double = when (type) {
            VehicleType.BIKE -> 55.0
            VehicleType.SCOOTER -> 46.0
            VehicleType.CAR -> 16.0
        }
    ) {
        val safeTank = tankCapacity.coerceIn(2.0, 120.0)
        val safeMileage = fallbackMileage.coerceIn(5.0, 120.0)
        val safeWarnKm = reserveWarningKm.coerceIn(1.0, 300.0)
        val equivalentLiters = (safeWarnKm / safeMileage).coerceIn(0.2, safeTank * 0.45)
        val v = Vehicle(
            id = "veh_${System.currentTimeMillis()}",
            name = name.trim(),
            type = type,
            tankCapacityLiters = safeTank,
            reserveWarningLiters = equivalentLiters,
            defaultPricePerLiter = pricePerLiter.coerceAtLeast(1.0),
            estimatedDailyKm = dailyKm.coerceIn(1.0, 400.0),
            fallbackMileageKmpl = safeMileage,
            serviceIntervalKm = serviceIntervalKm.coerceIn(500.0, 50_000.0),
            serviceIntervalMonths = serviceIntervalMonths.coerceIn(1, 36),
            currentOdometerKm = 0.0,
            reserveWarningKm = safeWarnKm
        )
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertVehicle(v)
            repo.saveActiveVehicleId(v.id)
            activeVehicleIdFlow.value = v.id
        }
    }

    fun updateVehicle(
        vehicleId: String,
        name: String,
        type: VehicleType,
        tankCapacity: Double,
        reserveWarningKm: Double,
        dailyKm: Double,
        pricePerLiter: Double,
        serviceIntervalKm: Double,
        serviceIntervalMonths: Int,
        fallbackMileage: Double
    ) {
        val existing = uiState.value.vehicles.firstOrNull { it.id == vehicleId } ?: return
        val safeTank = tankCapacity.coerceIn(2.0, 120.0)
        val safeMileage = fallbackMileage.coerceIn(5.0, 120.0)
        val safeWarnKm = reserveWarningKm.coerceIn(1.0, 300.0)
        val equivalentLiters = (safeWarnKm / safeMileage).coerceIn(0.2, safeTank * 0.45)
        val nextManual = if (existing.manualMileageKmpl != null && kotlin.math.abs(safeMileage - existing.fallbackMileageKmpl) > 0.01) {
            safeMileage
        } else {
            existing.manualMileageKmpl
        }
        val updated = existing.copy(
            name = name.trim(),
            type = type,
            tankCapacityLiters = safeTank,
            reserveWarningLiters = equivalentLiters,
            defaultPricePerLiter = pricePerLiter.coerceAtLeast(1.0),
            estimatedDailyKm = dailyKm.coerceIn(1.0, 400.0),
            fallbackMileageKmpl = safeMileage,
            serviceIntervalKm = serviceIntervalKm.coerceIn(500.0, 50_000.0),
            serviceIntervalMonths = serviceIntervalMonths.coerceIn(1, 36),
            reserveWarningKm = safeWarnKm,
            manualMileageKmpl = nextManual
        )
        viewModelScope.launch(Dispatchers.IO) { repo.updateVehicle(updated) }
    }

    fun deleteVehicle(vehicleId: String) {
        val list = uiState.value.vehicles
        if (list.size <= 1) return
        val fallbackId = list.firstOrNull { it.id != vehicleId }?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteVehicle(vehicleId)
            if (activeVehicleIdFlow.value == vehicleId) {
                repo.saveActiveVehicleId(fallbackId)
                activeVehicleIdFlow.value = fallbackId
            }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch(Dispatchers.IO) { repo.clearSeedData() }
    }

    fun clearHistoryForActiveVehicle() {
        val activeId = uiState.value.activeVehicleId.ifBlank { return }
        viewModelScope.launch(Dispatchers.IO) { repo.clearFuelLogsForVehicle(activeId) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        remindersFlow.value = enabled
        repo.setRemindersEnabled(enabled)
    }

    fun setHinglish(enabled: Boolean) {
        hinglishFlow.value = enabled
        repo.setHinglish(enabled)
    }

    fun setAutoTrackingEnabled(enabled: Boolean) {
        autoTrackingFlow.value = enabled
        repo.setAutoTrackingEnabled(enabled)
        if (enabled) {
            AutoRideTrackerService.start(getApplication(), manualStart = false)
        } else {
            AutoRideTrackerService.sendAction(getApplication(), AutoRideTrackerService.ACTION_STOP)
        }
    }

    fun startManualRide() {
        autoTrackingFlow.value = true
        repo.setAutoTrackingEnabled(true)
        AutoRideTrackerService.start(getApplication(), manualStart = true)
    }

    fun saveActiveRideNow() {
        AutoRideTrackerService.sendAction(getApplication(), AutoRideTrackerService.ACTION_SAVE_NOW)
    }

    fun discardActiveRide() {
        AutoRideTrackerService.sendAction(getApplication(), AutoRideTrackerService.ACTION_DISCARD)
    }

    fun buildCsvReport(): String {
        val a = uiState.value.analytics
        return FuelCalculator.exportCsv(a.vehicle, a.historyWithMileage)
    }

    fun sendTestWarning() {
        val a = uiState.value.analytics
        val title = if (hinglishFlow.value) {
            "Petrol Warning: ${a.vehicle.name}"
        } else {
            "Refuel Reminder: ${a.vehicle.name}"
        }
        val body = if (hinglishFlow.value) {
            "Average ${"%.1f".format(a.averageMileageKmpl)} km/L ke hisaab se " +
                "~${a.remainingKm.roundToInt()} km bacha hai. Refuel day: ${FuelCalculator.formatWarningDay(a.predictedRefuelDateMs)}"
        } else {
            "At ${"%.1f".format(a.averageMileageKmpl)} km/L avg, " +
                "~${a.remainingKm.roundToInt()} km left. Predicted refuel: ${FuelCalculator.formatWarningDay(a.predictedRefuelDateMs)}"
        }
        RefuelReminderScheduler.showNotificationNow(getApplication(), title, body)
    }
}
