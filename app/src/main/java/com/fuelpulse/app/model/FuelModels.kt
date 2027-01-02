package com.fuelpulse.app.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

enum class VehicleType(val label: String) {
    SCOOTER("Scooter"),
    BIKE("Bike"),
    CAR("Car")
}

enum class RefuelStatus {
    SAFE,
    LOW_SOON,
    REFUEL_TODAY,
    NEEDS_DATA
}

enum class ServiceDueStatus {
    OK,
    DUE_SOON,
    OVERDUE
}

data class Vehicle(
    val id: String,
    val name: String,
    val type: VehicleType,
    val tankCapacityLiters: Double,
    val reserveWarningLiters: Double,
    val defaultPricePerLiter: Double,
    val estimatedDailyKm: Double,
    val fallbackMileageKmpl: Double,
    val serviceIntervalKm: Double = 3_500.0,
    val serviceIntervalMonths: Int = 5,
    val currentOdometerKm: Double = 0.0,
    val reserveWarningKm: Double = 10.0,
    val manualMileageKmpl: Double? = null
)

data class VehiclePreset(
    val name: String,
    val type: VehicleType,
    val tankCapacityLiters: Double,
    val reserveWarningLiters: Double,
    val fallbackMileageKmpl: Double,
    val serviceIntervalKm: Double,
    val serviceIntervalMonths: Int,
    val reserveWarningKm: Double = 10.0
)

object VehiclePresets {
    val all: List<VehiclePreset> = listOf(
        VehiclePreset(
            name = "Scooter",
            type = VehicleType.SCOOTER,
            tankCapacityLiters = 5.0,
            reserveWarningLiters = 1.0,
            fallbackMileageKmpl = 46.0,
            serviceIntervalKm = 3_500.0,
            serviceIntervalMonths = 4,
            reserveWarningKm = 10.0
        ),
        VehiclePreset(
            name = "Bike",
            type = VehicleType.BIKE,
            tankCapacityLiters = 10.0,
            reserveWarningLiters = 1.5,
            fallbackMileageKmpl = 55.0,
            serviceIntervalKm = 4_000.0,
            serviceIntervalMonths = 5,
            reserveWarningKm = 10.0
        ),
        VehiclePreset(
            name = "Car",
            type = VehicleType.CAR,
            tankCapacityLiters = 35.0,
            reserveWarningLiters = 5.0,
            fallbackMileageKmpl = 16.0,
            serviceIntervalKm = 10_000.0,
            serviceIntervalMonths = 12,
            reserveWarningKm = 30.0
        )
    )
}

data class FillUpEntry(
    val id: String,
    val vehicleId: String,
    val timestampMs: Long,
    val odometerKm: Double,
    val liters: Double,
    val pricePerLiter: Double,
    val isFullTank: Boolean,
    val note: String = ""
) {
    val totalCost: Double get() = liters * pricePerLiter
}

data class ServiceLog(
    val id: String,
    val vehicleId: String,
    val timestampMs: Long,
    val odometerKm: Double,
    val costInr: Double,
    val notes: String = ""
)

data class TripLog(
    val id: String,
    val vehicleId: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val distanceKm: Double,
    val maxSpeedKmh: Double,
    val avgSpeedKmh: Double,
    val autoDetected: Boolean = true
)

data class FillUpWithMileage(
    val entry: FillUpEntry,
    val distanceSincePrevKm: Double?,
    val mileageKmpl: Double?,
    val costPerKm: Double?
)

data class ServiceSummary(
    val lastService: ServiceLog?,
    val intervalKm: Double,
    val intervalMonths: Int,
    val kmSinceService: Double,
    val kmRemaining: Double,
    val nextDueOdometerKm: Double,
    val kmProgress: Float,
    val daysRemaining: Int,
    val nextDueDateMs: Long,
    val daysProgress: Float,
    val status: ServiceDueStatus,
    val totalServiceSpent: Double
)

data class VehicleAnalytics(
    val vehicle: Vehicle,
    val currentOdometerKm: Double,
    val lastFillOdometerKm: Double,
    val averageMileageKmpl: Double,
    val lastMileageKmpl: Double?,
    val bestMileageKmpl: Double?,
    val costPerKm: Double,
    val dailyKmUsed: Double,
    val dailyKmFromGps: Boolean,
    val todayTrackedKm: Double,
    val estimatedFuelLeftLiters: Double,
    val remainingKm: Double,
    val usableRemainingKm: Double,
    val tankPercent: Float,
    val daysUntilWarning: Double,
    val predictedRefuelDateMs: Long?,
    val status: RefuelStatus,
    val totalSpentThisMonth: Double,
    val totalLitersThisMonth: Double,
    val historyWithMileage: List<FillUpWithMileage>,
    val serviceSummary: ServiceSummary
)

data class MonthlySpendSummary(
    val year: Int,
    val monthZeroBased: Int,
    val label: String,
    val totalCostInr: Double,
    val totalLiters: Double,
    val fillCount: Int
)

data class YearlySpendSummary(
    val year: Int,
    val totalCostInr: Double,
    val totalLiters: Double,
    val fillCount: Int,
    val activeMonths: Int
)

object FuelCalculator {

    private const val DAY_MS = 86_400_000L

    const val RIDE_START_SPEED_KMH = 5.0
    const val RIDE_FAST_START_SPEED_KMH = 12.0
    const val RIDE_INSTANT_START_SPEED_KMH = 15.0
    const val RIDE_STOP_SPEED_KMH = 3.0
    const val MAX_PLAUSIBLE_SPEED_KMH = 190.0
    const val MAX_GPS_ACCURACY_METERS = 30.0
    const val AUTO_START_MAX_ACCURACY_METERS = 35.0
    const val AUTO_START_MAX_SPEED_ACCURACY_MPS = 4.0
    const val FALLBACK_MAX_ACCURACY_METERS = 25.0
    const val AUTO_START_MIN_SAMPLES = 2
    const val STATIONARY_SPEED_DEADBAND_KMH = 1.8
    const val MIN_STEP_DISTANCE_METERS = 4.0
    const val ODOMETER_FLUSH_STEP_METERS = 50.0
    const val MOTION_WINDOW_MS = 6_000L

    /** Compute how many km need to be flushed to the persisted odometer without double-counting. */
    fun computeOdometerFlushDeltaKm(totalTripMeters: Double, alreadyFlushedMeters: Double): Double {
        val deltaMeters = totalTripMeters - alreadyFlushedMeters
        return if (deltaMeters > 0.0) deltaMeters / 1000.0 else 0.0
    }

    /** Convert rupees paid and fuel rate into liters cleanly. */
    fun rupeesToLiters(amountRupees: Double, pricePerLiter: Double): Double {
        if (amountRupees <= 0.0 || pricePerLiter <= 0.0) return 0.0
        return amountRupees / pricePerLiter
    }

    /**
     * Resolve trustworthy speed (km/h) without letting indoor coordinate drift override a stationary 0 km/h Doppler fix.
     */
    fun resolveSpeedKmh(
        hasDopplerSpeed: Boolean,
        dopplerSpeedMps: Float,
        hasSpeedAccuracy: Boolean,
        speedAccuracyMps: Float,
        stepMeters: Double,
        dtSec: Double,
        accuracyMeters: Float
    ): Double {
        val rawSpeedKmh = if (hasDopplerSpeed) {
            val chipKmh = (dopplerSpeedMps.coerceAtLeast(0f) * 3.6)
            if (hasSpeedAccuracy && speedAccuracyMps > AUTO_START_MAX_SPEED_ACCURACY_MPS && chipKmh < RIDE_FAST_START_SPEED_KMH) {
                0.0
            } else {
                chipKmh
            }
        } else {
            val minReliableStep = maxOf(MIN_STEP_DISTANCE_METERS, accuracyMeters.toDouble() * 0.65)
            if (dtSec >= 0.8 && accuracyMeters <= FALLBACK_MAX_ACCURACY_METERS && stepMeters >= minReliableStep) {
                (stepMeters / dtSec) * 3.6
            } else {
                0.0
            }
        }

        return when {
            rawSpeedKmh > MAX_PLAUSIBLE_SPEED_KMH -> 0.0
            rawSpeedKmh < STATIONARY_SPEED_DEADBAND_KMH -> 0.0
            else -> rawSpeedKmh
        }
    }

    /**
     * Fast, no-meter-gate auto-ride detector:
     * - Vehicle speed >= 15 km/h (real GPS Doppler): instant start on the very first valid fix.
     * - Vehicle speed >= 12 km/h: starts after 2 consecutive valid fixes (~2 sec).
     * - Slow riding >= 5 km/h: starts after 2 consecutive valid fixes when phone motion/vibration is active
     *   (or when no motion sensor exists). Blocks fake slow GPS drift while sitting completely still.
     */
    fun shouldConfirmAutoRideStart(
        isGpsProvider: Boolean,
        accuracyMeters: Float,
        speedKmh: Double,
        hasSpeedAccuracy: Boolean,
        speedAccuracyMps: Float,
        consecutiveSamples: Int,
        motionSensorAvailable: Boolean,
        motionDetectedRecently: Boolean
    ): Boolean {
        if (!isGpsProvider) return false
        if (accuracyMeters > AUTO_START_MAX_ACCURACY_METERS) return false
        if (speedKmh < RIDE_START_SPEED_KMH) return false
        if (hasSpeedAccuracy && speedAccuracyMps > AUTO_START_MAX_SPEED_ACCURACY_MPS && speedKmh < RIDE_FAST_START_SPEED_KMH) {
            return false
        }
        // Instant start when already moving at clear vehicle speed (>= 15 km/h)
        if (speedKmh >= RIDE_INSTANT_START_SPEED_KMH && consecutiveSamples >= 1) {
            return true
        }
        if (consecutiveSamples < AUTO_START_MIN_SAMPLES) return false
        // Fast vehicle speed (>= 12 km/h) starts even if phone is in a damped holder
        if (speedKmh >= RIDE_FAST_START_SPEED_KMH) return true
        // Low speed (5–11.9 km/h): require phone movement/vibration when sensor is available to avoid sitting-still drift
        return !motionSensorAvailable || motionDetectedRecently
    }

    /** Reject noisy indoor GPS jumps inside the accuracy circle and impossible speed spikes. */
    fun shouldAcceptGpsStep(
        accuracyMeters: Float,
        stepDistanceMeters: Double,
        computedSpeedKmh: Double
    ): Boolean {
        if (accuracyMeters > MAX_GPS_ACCURACY_METERS) return false
        val minStep = maxOf(MIN_STEP_DISTANCE_METERS, accuracyMeters.toDouble() * 0.5)
        if (stepDistanceMeters < minStep) return false
        if (computedSpeedKmh > MAX_PLAUSIBLE_SPEED_KMH) return false
        return true
    }

    /** Compute "Next Service Due" progress in both km and days from the latest ServiceLog. */
    fun computeServiceSummary(
        vehicle: Vehicle,
        currentOdometerKm: Double,
        serviceLogs: List<ServiceLog>,
        nowMs: Long = System.currentTimeMillis()
    ): ServiceSummary {
        val vehicleServices = serviceLogs
            .filter { it.vehicleId == vehicle.id }
            .sortedWith(compareByDescending<ServiceLog> { it.timestampMs }.thenByDescending { it.odometerKm })

        val lastService = vehicleServices.firstOrNull()
        val intervalKm = vehicle.serviceIntervalKm.coerceAtLeast(500.0)
        val intervalMonths = vehicle.serviceIntervalMonths.coerceAtLeast(1)

        val baseOdo = lastService?.odometerKm ?: 0.0
        val baseTimeMs = lastService?.timestampMs ?: nowMs

        val nextDueOdo = baseOdo + intervalKm
        val kmSince = (currentOdometerKm - baseOdo).coerceAtLeast(0.0)
        val kmRemaining = nextDueOdo - currentOdometerKm
        val kmProgress = (kmSince / intervalKm).toFloat().coerceIn(0f, 1f)

        val dueCal = Calendar.getInstance().apply {
            timeInMillis = baseTimeMs
            add(Calendar.MONTH, intervalMonths)
        }
        val nextDueDateMs = dueCal.timeInMillis
        val totalDaysInCycle = max(1.0, ((nextDueDateMs - baseTimeMs).toDouble() / DAY_MS.toDouble()))
        val daysElapsed = ((nowMs - baseTimeMs).toDouble() / DAY_MS.toDouble()).coerceAtLeast(0.0)
        val daysRemaining = ceil(((nextDueDateMs - nowMs).toDouble() / DAY_MS.toDouble())).toInt()
        val daysProgress = (daysElapsed / totalDaysInCycle).toFloat().coerceIn(0f, 1f)

        val status = when {
            kmRemaining <= 0.0 || daysRemaining <= 0 -> ServiceDueStatus.OVERDUE
            kmRemaining <= intervalKm * 0.15 || daysRemaining <= 15 -> ServiceDueStatus.DUE_SOON
            else -> ServiceDueStatus.OK
        }

        return ServiceSummary(
            lastService = lastService,
            intervalKm = intervalKm,
            intervalMonths = intervalMonths,
            kmSinceService = kmSince,
            kmRemaining = kmRemaining,
            nextDueOdometerKm = nextDueOdo,
            kmProgress = kmProgress,
            daysRemaining = daysRemaining,
            nextDueDateMs = nextDueDateMs,
            daysProgress = daysProgress,
            status = status,
            totalServiceSpent = vehicleServices.sumOf { it.costInr }
        )
    }

    /**
     * Compute per-fill mileage (km/L), auto-learned daily km (from GPS trips when available),
     * remaining fuel estimate, warning level, next service countdown (km & days), and predicted refuel date.
     */
    fun analyze(
        vehicle: Vehicle,
        entries: List<FillUpEntry>,
        manualOdometerKm: Double?,
        trips: List<TripLog> = emptyList(),
        serviceLogs: List<ServiceLog> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): VehicleAnalytics {
        val vehicleTrips = trips.filter { it.vehicleId == vehicle.id }
        val todayStartCal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayTrackedKm = vehicleTrips
            .filter { it.endTimeMs >= todayStartCal.timeInMillis }
            .sumOf { it.distanceKm }

        val sorted = entries
            .filter { it.vehicleId == vehicle.id }
            .sortedWith(compareBy<FillUpEntry> { it.odometerKm }.thenBy { it.timestampMs })

        val latestServiceOdo = serviceLogs
            .filter { it.vehicleId == vehicle.id }
            .maxOfOrNull { it.odometerKm } ?: 0.0

        val (resolvedDailyKm, fromGps) = computeDailyKmFromTrips(vehicleTrips, vehicle.estimatedDailyKm, nowMs)

        if (sorted.isEmpty()) {
            val baseOdo = maxOf(manualOdometerKm ?: 0.0, vehicle.currentOdometerKm, latestServiceOdo)
            val serviceSummary = computeServiceSummary(vehicle, baseOdo, serviceLogs, nowMs)
            val resolvedMileage = vehicle.manualMileageKmpl?.takeIf { it in 3.0..150.0 } ?: vehicle.fallbackMileageKmpl
            return VehicleAnalytics(
                vehicle = vehicle,
                currentOdometerKm = baseOdo,
                lastFillOdometerKm = baseOdo,
                averageMileageKmpl = resolvedMileage,
                lastMileageKmpl = null,
                bestMileageKmpl = null,
                costPerKm = if (resolvedMileage > 0) vehicle.defaultPricePerLiter / resolvedMileage else 0.0,
                dailyKmUsed = resolvedDailyKm,
                dailyKmFromGps = fromGps,
                todayTrackedKm = todayTrackedKm,
                estimatedFuelLeftLiters = 0.0,
                remainingKm = 0.0,
                usableRemainingKm = 0.0,
                tankPercent = 0f,
                daysUntilWarning = 0.0,
                predictedRefuelDateMs = null,
                status = RefuelStatus.NEEDS_DATA,
                totalSpentThisMonth = 0.0,
                totalLitersThisMonth = 0.0,
                historyWithMileage = emptyList(),
                serviceSummary = serviceSummary
            )
        }

        val enriched = mutableListOf<FillUpWithMileage>()
        var lastFullIndex: Int? = null
        var accumulatedLiters = 0.0

        sorted.forEachIndexed { idx, entry ->
            val prev = if (idx > 0) sorted[idx - 1] else null
            val distSincePrev = prev?.let { (entry.odometerKm - it.odometerKm).takeIf { d -> d > 0.5 } }

            var mileage: Double? = null
            val prevFullIdx = lastFullIndex
            if (entry.isFullTank && prevFullIdx != null) {
                val prevFull = sorted[prevFullIdx]
                val dist = entry.odometerKm - prevFull.odometerKm
                val fuelUsed = accumulatedLiters + entry.liters
                if (dist > 0.5 && fuelUsed > 0.05) {
                    val m = dist / fuelUsed
                    if (m in 3.0..150.0) mileage = m
                }
                lastFullIndex = idx
                accumulatedLiters = 0.0
            } else if (entry.isFullTank) {
                lastFullIndex = idx
                accumulatedLiters = 0.0
            } else if (prev != null && distSincePrev != null && prev.liters > 0.05) {
                val m = distSincePrev / prev.liters
                if (m in 3.0..150.0) mileage = m
                accumulatedLiters += entry.liters
            }

            val costPerKm = mileage?.takeIf { it > 0 }?.let { entry.pricePerLiter / it }
            enriched.add(FillUpWithMileage(entry, distSincePrev, mileage, costPerKm))
        }

        val validMileages = enriched.mapNotNull { it.mileageKmpl }
        val avgMileage = vehicle.manualMileageKmpl?.takeIf { it in 3.0..150.0 }
            ?: if (validMileages.isNotEmpty()) validMileages.average() else vehicle.fallbackMileageKmpl
        val lastMileage = validMileages.lastOrNull()
        val bestMileage = validMileages.maxOrNull()

        val lastEntry = sorted.last()
        val latestPrice = lastEntry.pricePerLiter.takeIf { it > 0 } ?: vehicle.defaultPricePerLiter
        val costPerKm = if (avgMileage > 0) latestPrice / avgMileage else 0.0

        val currentOdo = maxOf(lastEntry.odometerKm, manualOdometerKm ?: 0.0, vehicle.currentOdometerKm, latestServiceOdo)

        val fuelAfterLastFill = if (lastEntry.isFullTank) {
            vehicle.tankCapacityLiters
        } else {
            lastEntry.liters.coerceAtMost(vehicle.tankCapacityLiters)
        }

        val kmDrivenSinceOdo = (currentOdo - lastEntry.odometerKm).coerceAtLeast(0.0)
        val daysSinceFill = ((nowMs - lastEntry.timestampMs).coerceAtLeast(0L)).toDouble() / DAY_MS.toDouble()
        val estimatedKmSinceFill = if (kmDrivenSinceOdo > 0.1) {
            kmDrivenSinceOdo
        } else {
            (daysSinceFill * resolvedDailyKm).coerceAtLeast(0.0)
        }

        val fuelUsedSinceFill = if (avgMileage > 0) estimatedKmSinceFill / avgMileage else 0.0
        val fuelLeft = (fuelAfterLastFill - fuelUsedSinceFill).coerceIn(0.0, vehicle.tankCapacityLiters)
        val remainingKm = (fuelLeft * avgMileage).coerceAtLeast(0.0)

        val warnKm = vehicle.reserveWarningKm.coerceIn(1.0, (vehicle.tankCapacityLiters * avgMileage).coerceAtLeast(10.0))
        val usableKm = (remainingKm - warnKm).coerceAtLeast(0.0)
        val tankPercent = (fuelLeft / vehicle.tankCapacityLiters.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

        val daysUntilWarning = if (resolvedDailyKm > 0.5) usableKm / resolvedDailyKm else 0.0
        val predictedRefuelDateMs = if (resolvedDailyKm > 0.5) {
            nowMs + (daysUntilWarning * DAY_MS).toLong()
        } else {
            null
        }

        val status = when {
            remainingKm <= warnKm -> RefuelStatus.REFUEL_TODAY
            remainingKm <= warnKm + (resolvedDailyKm * 0.5).coerceAtLeast(10.0) || daysUntilWarning <= 1.0 -> RefuelStatus.LOW_SOON
            else -> RefuelStatus.SAFE
        }

        val monthStartCal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthEntries = sorted.filter { it.timestampMs >= monthStartCal.timeInMillis }
        val spentMonth = monthEntries.sumOf { it.totalCost }
        val litersMonth = monthEntries.sumOf { it.liters }

        val serviceSummary = computeServiceSummary(vehicle, currentOdo, serviceLogs, nowMs)

        return VehicleAnalytics(
            vehicle = vehicle,
            currentOdometerKm = currentOdo,
            lastFillOdometerKm = lastEntry.odometerKm,
            averageMileageKmpl = avgMileage,
            lastMileageKmpl = lastMileage,
            bestMileageKmpl = bestMileage,
            costPerKm = costPerKm,
            dailyKmUsed = resolvedDailyKm,
            dailyKmFromGps = fromGps,
            todayTrackedKm = todayTrackedKm,
            estimatedFuelLeftLiters = fuelLeft,
            remainingKm = remainingKm,
            usableRemainingKm = usableKm,
            tankPercent = tankPercent,
            daysUntilWarning = daysUntilWarning,
            predictedRefuelDateMs = predictedRefuelDateMs,
            status = status,
            totalSpentThisMonth = spentMonth,
            totalLitersThisMonth = litersMonth,
            historyWithMileage = enriched.reversed(),
            serviceSummary = serviceSummary
        )
    }

    private fun computeDailyKmFromTrips(
        trips: List<TripLog>,
        fallbackDailyKm: Double,
        nowMs: Long
    ): Pair<Double, Boolean> {
        val recent = trips.filter { it.distanceKm >= 0.2 && it.endTimeMs >= nowMs - 14 * DAY_MS }
        if (recent.isEmpty()) return fallbackDailyKm to false
        val totalKm = recent.sumOf { it.distanceKm }
        val earliest = recent.minOf { it.startTimeMs }
        val spanDays = max(1.0, ((nowMs - earliest).toDouble() / DAY_MS.toDouble()))
        val computed = (totalKm / spanDays).coerceIn(2.0, 400.0)
        return computed to (totalKm >= 1.0)
    }

    fun formatWarningDay(timestampMs: Long?, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs == null) return "Add a fill-up"
        val diffDays = ceil((timestampMs - nowMs).toDouble() / DAY_MS.toDouble()).toInt()
        return when {
            diffDays <= 0 -> "Today (Aaj!)"
            diffDays == 1 -> "Tomorrow (Kal)"
            else -> {
                val fmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
                fmt.format(Date(timestampMs))
            }
        }
    }

    fun formatShortDate(timestampMs: Long): String {
        val fmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    /** Group fuel logs by calendar month (newest first) for the Monthly spend section. */
    fun computeMonthlySpend(entries: List<FillUpEntry>): List<MonthlySpendSummary> {
        if (entries.isEmpty()) return emptyList()
        val labelFmt = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
        val cal = Calendar.getInstance()
        return entries
            .groupBy { entry ->
                cal.timeInMillis = entry.timestampMs
                cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
            }
            .map { (yearMonth, list) ->
                val (year, month) = yearMonth
                cal.set(year, month, 1, 12, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                MonthlySpendSummary(
                    year = year,
                    monthZeroBased = month,
                    label = labelFmt.format(Date(cal.timeInMillis)),
                    totalCostInr = list.sumOf { it.totalCost },
                    totalLiters = list.sumOf { it.liters },
                    fillCount = list.size
                )
            }
            .sortedWith(compareByDescending<MonthlySpendSummary> { it.year }.thenByDescending { it.monthZeroBased })
    }

    /** Group fuel logs by calendar year (newest first) for the Yearly spend section. */
    fun computeYearlySpend(entries: List<FillUpEntry>): List<YearlySpendSummary> {
        if (entries.isEmpty()) return emptyList()
        val cal = Calendar.getInstance()
        return entries
            .groupBy { entry ->
                cal.timeInMillis = entry.timestampMs
                cal.get(Calendar.YEAR)
            }
            .map { (year, list) ->
                val activeMonths = list.map { entry ->
                    cal.timeInMillis = entry.timestampMs
                    cal.get(Calendar.MONTH)
                }.toSet().size
                YearlySpendSummary(
                    year = year,
                    totalCostInr = list.sumOf { it.totalCost },
                    totalLiters = list.sumOf { it.liters },
                    fillCount = list.size,
                    activeMonths = activeMonths
                )
            }
            .sortedByDescending { it.year }
    }

    fun exportCsv(vehicle: Vehicle, rows: List<FillUpWithMileage>): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        sb.append("Vehicle,Date,Odometer_km,Liters,Price_per_L,Total_INR,Full_Tank,Distance_km,Mileage_kmpl,Note\n")
        rows.sortedBy { it.entry.odometerKm }.forEach { row ->
            val e = row.entry
            val safeNote = e.note.replace(",", " ").replace("\n", " ")
            sb.append(
                listOf(
                    vehicle.name.replace(",", " "),
                    dateFmt.format(Date(e.timestampMs)),
                    "%.1f".format(Locale.US, e.odometerKm),
                    "%.2f".format(Locale.US, e.liters),
                    "%.2f".format(Locale.US, e.pricePerLiter),
                    "%.2f".format(Locale.US, e.totalCost),
                    if (e.isFullTank) "Yes" else "No",
                    row.distanceSincePrevKm?.let { "%.1f".format(Locale.US, it) } ?: "",
                    row.mileageKmpl?.let { "%.2f".format(Locale.US, it) } ?: "",
                    safeNote
                ).joinToString(",")
            ).append('\n')
        }
        return sb.toString()
    }
}
