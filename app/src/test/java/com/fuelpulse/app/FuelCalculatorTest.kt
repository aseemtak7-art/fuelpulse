package com.fuelpulse.app

import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.RefuelStatus
import com.fuelpulse.app.model.Vehicle
import com.fuelpulse.app.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelCalculatorTest {

    private val testBike = Vehicle(
        id = "bike1",
        name = "Test Bike",
        type = VehicleType.BIKE,
        tankCapacityLiters = 10.0,
        reserveWarningLiters = 1.5,
        defaultPricePerLiter = 100.0,
        estimatedDailyKm = 30.0,
        fallbackMileageKmpl = 50.0,
        reserveWarningKm = 10.0
    )

    @Test
    fun rupeesToLiters_convertsAccurately() {
        assertEquals(5.0, FuelCalculator.rupeesToLiters(500.0, 100.0), 0.001)
        assertEquals(1.33, FuelCalculator.rupeesToLiters(150.0, 112.78), 0.005)
        assertEquals(0.0, FuelCalculator.rupeesToLiters(500.0, 0.0), 0.001)
    }

    @Test
    fun analyze_computesExactFullToFullMileageAndSafeStatus() {
        val day = 86_400_000L
        val now = 100L * day
        val entries = listOf(
            FillUpEntry("1", "bike1", now - 10 * day, odometerKm = 1000.0, liters = 8.0, pricePerLiter = 100.0, isFullTank = true),
            FillUpEntry("2", "bike1", now, odometerKm = 1250.0, liters = 5.0, pricePerLiter = 100.0, isFullTank = true)
        )

        val result = FuelCalculator.analyze(testBike, entries, manualOdometerKm = 1250.0, nowMs = now)
        assertEquals(50.0, result.averageMileageKmpl, 0.1)
        assertEquals(2.0, result.costPerKm, 0.01)
        assertEquals(RefuelStatus.SAFE, result.status)
        assertNotNull(result.predictedRefuelDateMs)
    }

    @Test
    fun analyze_usesManualMileageOverrideEvenWithFullTankLogs() {
        val day = 86_400_000L
        val now = 100L * day
        val entries = listOf(
            FillUpEntry("1", "bike1", now - 10 * day, odometerKm = 1000.0, liters = 8.0, pricePerLiter = 100.0, isFullTank = true),
            FillUpEntry("2", "bike1", now, odometerKm = 1250.0, liters = 5.0, pricePerLiter = 100.0, isFullTank = true)
        )

        // Logs average 50 km/L, but user taps Home mileage tile and sets 45 km/L manually
        val manualBike = testBike.copy(manualMileageKmpl = 45.0, fallbackMileageKmpl = 45.0)
        val overridden = FuelCalculator.analyze(manualBike, entries, manualOdometerKm = 1250.0, nowMs = now)
        assertEquals(45.0, overridden.averageMileageKmpl, 0.01)
        assertEquals(100.0 / 45.0, overridden.costPerKm, 0.01)
        assertEquals(10.0 * 45.0, overridden.remainingKm, 0.5)

        // Clearing manual override reverts cleanly to full-to-full calculated 50 km/L
        val autoAgain = FuelCalculator.analyze(manualBike.copy(manualMileageKmpl = null), entries, manualOdometerKm = 1250.0, nowMs = now)
        assertEquals(50.0, autoAgain.averageMileageKmpl, 0.1)
    }

    @Test
    fun analyze_triggersRefuelTodayByKmNotLiters() {
        val day = 86_400_000L
        val now = 100L * day
        val entries = listOf(
            FillUpEntry("1", "bike1", now - 10 * day, odometerKm = 1000.0, liters = 8.0, pricePerLiter = 100.0, isFullTank = true),
            FillUpEntry("2", "bike1", now - 5 * day, odometerKm = 1250.0, liters = 5.0, pricePerLiter = 100.0, isFullTank = true)
        )

        // Drove 435 km -> 65 km left (> 10 km threshold -> still SAFE, even though fuelLeft is 1.3L < 1.5L!)
        val safeAt65 = FuelCalculator.analyze(testBike, entries, manualOdometerKm = 1685.0, nowMs = now)
        assertEquals(RefuelStatus.SAFE, safeAt65.status)

        // Drove 491 km -> 9 km left (<= 10 km threshold -> REFUEL_TODAY!)
        val warnAt9 = FuelCalculator.analyze(testBike, entries, manualOdometerKm = 1741.0, nowMs = now)
        assertEquals(RefuelStatus.REFUEL_TODAY, warnAt9.status)
        assertTrue(warnAt9.remainingKm <= testBike.reserveWarningKm)
    }

    @Test
    fun analyze_matches45KmplAnd10KmWarningExample() {
        val day = 86_400_000L
        val now = 100L * day
        val scooter = Vehicle(
            id = "sc45",
            name = "My Scooter",
            type = VehicleType.SCOOTER,
            tankCapacityLiters = 5.0,
            reserveWarningLiters = 1.0,
            defaultPricePerLiter = 112.78,
            estimatedDailyKm = 20.0,
            fallbackMileageKmpl = 45.0,
            reserveWarningKm = 10.0
        )
        // ₹150 @ ₹112.78/L = 1.33 L -> ~59.85 km total range at 45 km/L
        val liters = FuelCalculator.rupeesToLiters(150.0, 112.78)
        val entries = listOf(
            FillUpEntry("f1", "sc45", now, odometerKm = 1000.0, liters = liters, pricePerLiter = 112.78, isFullTank = false)
        )

        val fresh = FuelCalculator.analyze(scooter, entries, manualOdometerKm = 1000.0, nowMs = now)
        assertEquals(RefuelStatus.SAFE, fresh.status)
        assertEquals(59.85, fresh.remainingKm, 0.5)

        val soon = FuelCalculator.analyze(scooter, entries, manualOdometerKm = 1040.0, nowMs = now)
        assertEquals(RefuelStatus.LOW_SOON, soon.status)

        val critical = FuelCalculator.analyze(scooter, entries, manualOdometerKm = 1051.0, nowMs = now)
        assertEquals(RefuelStatus.REFUEL_TODAY, critical.status)
        assertTrue(critical.remainingKm <= 10.0)
    }

    @Test
    fun liveOdometerFlush_advances22866To22872WithoutDoubleCounting() {
        var storedOdoKm = 22_866.0
        var totalTripMeters = 0.0
        var flushedMeters = 0.0

        // Simulate travelling 6.0 km in 50m GPS chunks
        repeat(100) {
            totalTripMeters += 50.0
            val deltaKm = FuelCalculator.computeOdometerFlushDeltaKm(totalTripMeters, flushedMeters)
            storedOdoKm += deltaKm
            flushedMeters = totalTripMeters
        }
        // At 5 km mid-trip, stored odometer is already 22871.0 km!
        assertEquals(22_871.0, storedOdoKm, 0.001)

        // Travel final 1.0 km (including a 35m tail below 50m flush threshold)
        totalTripMeters += 965.0
        val midFlush = FuelCalculator.computeOdometerFlushDeltaKm(totalTripMeters, flushedMeters)
        storedOdoKm += midFlush
        flushedMeters = totalTripMeters

        totalTripMeters += 35.0
        // Finalize flushes only the remaining 35m (0.035 km)
        val remainingDeltaKm = FuelCalculator.computeOdometerFlushDeltaKm(totalTripMeters, flushedMeters)
        assertEquals(0.035, remainingDeltaKm, 0.0001)
        storedOdoKm += remainingDeltaKm
        flushedMeters = totalTripMeters

        // Total odometer is exact 22872.0 km with zero double-counting
        assertEquals(22_872.0, storedOdoKm, 0.001)
        assertEquals(0.0, FuelCalculator.computeOdometerFlushDeltaKm(totalTripMeters, flushedMeters), 0.0001)
    }

    @Test
    fun analyze_returnsNeedsDataWhenNoEntries() {
        val result = FuelCalculator.analyze(testBike, emptyList(), manualOdometerKm = null)
        assertEquals(RefuelStatus.NEEDS_DATA, result.status)
    }

    @Test
    fun exportCsv_includesHeaderAndCalculatedMileage() {
        val day = 86_400_000L
        val now = 100L * day
        val entries = listOf(
            FillUpEntry("1", "bike1", now - 5 * day, 1000.0, 5.0, 100.0, true, "Pump, One"),
            FillUpEntry("2", "bike1", now, 1250.0, 5.0, 100.0, true, "Highway HP")
        )
        val analytics = FuelCalculator.analyze(testBike, entries, 1250.0, nowMs = now)
        val csv = FuelCalculator.exportCsv(testBike, analytics.historyWithMileage)
        assertTrue(csv.startsWith("Vehicle,Date,Odometer_km,"))
        assertTrue(csv.contains("50.00"))
        assertTrue(csv.contains("Pump  One"))
    }

    @Test
    fun shouldAcceptGpsStep_filtersIndoorNoiseAndSpikes() {
        assertTrue(FuelCalculator.shouldAcceptGpsStep(accuracyMeters = 10f, stepDistanceMeters = 15.0, computedSpeedKmh = 35.0))
        // Poor indoor accuracy rejected
        assertTrue(!FuelCalculator.shouldAcceptGpsStep(accuracyMeters = 60f, stepDistanceMeters = 20.0, computedSpeedKmh = 30.0))
        // Drift inside GPS accuracy circle rejected (20m accuracy, 6m jump)
        assertTrue(!FuelCalculator.shouldAcceptGpsStep(accuracyMeters = 20f, stepDistanceMeters = 6.0, computedSpeedKmh = 10.0))
        // Tiny jitter rejected
        assertTrue(!FuelCalculator.shouldAcceptGpsStep(accuracyMeters = 8f, stepDistanceMeters = 1.5, computedSpeedKmh = 4.0))
        // Impossible spike rejected
        assertTrue(!FuelCalculator.shouldAcceptGpsStep(accuracyMeters = 8f, stepDistanceMeters = 500.0, computedSpeedKmh = 260.0))
        // Auto-ride starts at >= 5 km/h with clean lower stop threshold
        assertEquals(5.0, FuelCalculator.RIDE_START_SPEED_KMH, 0.01)
        assertTrue(FuelCalculator.RIDE_STOP_SPEED_KMH < FuelCalculator.RIDE_START_SPEED_KMH)
    }

    @Test
    fun resolveSpeedKmh_trustsZeroDopplerAndBlocksIndoorDrift() {
        // Sitting still: hardware Doppler reports 0.0 m/s even while coordinates jump 6m in 2s -> MUST stay 0.0 km/h!
        val stationaryWithDrift = FuelCalculator.resolveSpeedKmh(
            hasDopplerSpeed = true,
            dopplerSpeedMps = 0.0f,
            hasSpeedAccuracy = true,
            speedAccuracyMps = 0.4f,
            stepMeters = 6.0,
            dtSec = 2.0,
            accuracyMeters = 15f
        )
        assertEquals(0.0, stationaryWithDrift, 0.01)

        // Noisy low-speed Doppler chip reading (>4.0 m/s uncertainty) -> suppressed to 0.0 km/h
        val noisyDoppler = FuelCalculator.resolveSpeedKmh(
            hasDopplerSpeed = true,
            dopplerSpeedMps = 1.8f,
            hasSpeedAccuracy = true,
            speedAccuracyMps = 4.5f,
            stepMeters = 4.0,
            dtSec = 2.0,
            accuracyMeters = 18f
        )
        assertEquals(0.0, noisyDoppler, 0.01)

        // No Doppler fallback with indoor drift inside error circle -> suppressed to 0.0 km/h
        val fallbackDrift = FuelCalculator.resolveSpeedKmh(
            hasDopplerSpeed = false,
            dopplerSpeedMps = 0f,
            hasSpeedAccuracy = false,
            speedAccuracyMps = 0f,
            stepMeters = 8.0,
            dtSec = 2.0,
            accuracyMeters = 18f
        )
        assertEquals(0.0, fallbackDrift, 0.01)

        // Real Doppler riding speed (15 km/h = 4.17 m/s) -> preserved accurately even with moderate speedAccuracy (2.2 m/s)
        val realRide = FuelCalculator.resolveSpeedKmh(
            hasDopplerSpeed = true,
            dopplerSpeedMps = 4.17f,
            hasSpeedAccuracy = true,
            speedAccuracyMps = 2.2f,
            stepMeters = 8.3,
            dtSec = 2.0,
            accuracyMeters = 12f
        )
        assertEquals(15.0, realRide, 0.2)
    }

    @Test
    fun shouldConfirmAutoRideStart_usesMotionAndFastSpeedWithoutMeterGate() {
        // Sitting still (no phone motion) with low GPS drift (6 km/h) -> BLOCKED!
        assertTrue(
            !FuelCalculator.shouldConfirmAutoRideStart(
                isGpsProvider = true,
                accuracyMeters = 12f,
                speedKmh = 6.0,
                hasSpeedAccuracy = true,
                speedAccuracyMps = 0.8f,
                consecutiveSamples = 3,
                motionSensorAvailable = true,
                motionDetectedRecently = false
            )
        )
        // Network/Wi-Fi provider -> BLOCKED!
        assertTrue(
            !FuelCalculator.shouldConfirmAutoRideStart(
                isGpsProvider = false,
                accuracyMeters = 10f,
                speedKmh = 18.0,
                hasSpeedAccuracy = true,
                speedAccuracyMps = 0.5f,
                consecutiveSamples = 3,
                motionSensorAvailable = true,
                motionDetectedRecently = true
            )
        )
        // Slow ride (>=5 km/h) WITH phone motion detected, 2 samples, NO meter wait -> STARTS!
        assertTrue(
            FuelCalculator.shouldConfirmAutoRideStart(
                isGpsProvider = true,
                accuracyMeters = 28f,
                speedKmh = 5.5,
                hasSpeedAccuracy = true,
                speedAccuracyMps = 2.0f,
                consecutiveSamples = 2,
                motionSensorAvailable = true,
                motionDetectedRecently = true
            )
        )
        // Already riding at >=15 km/h -> INSTANT start on very first valid GPS fix!
        assertTrue(
            FuelCalculator.shouldConfirmAutoRideStart(
                isGpsProvider = true,
                accuracyMeters = 22f,
                speedKmh = 18.0,
                hasSpeedAccuracy = true,
                speedAccuracyMps = 2.5f,
                consecutiveSamples = 1,
                motionSensorAvailable = true,
                motionDetectedRecently = false
            )
        )
    }

    @Test
    fun analyze_learnsDailyKmFromGpsTrips() {
        val day = 86_400_000L
        val now = 100L * day + 12 * 3_600_000L
        val entries = listOf(
            FillUpEntry("1", "bike1", now - 2 * day, 1000.0, 10.0, 100.0, true)
        )
        val trips = listOf(
            com.fuelpulse.app.model.TripLog("t1", "bike1", now - 2 * day, now - 2 * day + 1_800_000L, distanceKm = 40.0, maxSpeedKmh = 55.0, avgSpeedKmh = 34.0),
            com.fuelpulse.app.model.TripLog("t2", "bike1", now - 3_600_000L, now - 1_800_000L, distanceKm = 40.0, maxSpeedKmh = 60.0, avgSpeedKmh = 36.0)
        )
        val result = FuelCalculator.analyze(testBike, entries, manualOdometerKm = 1080.0, trips = trips, nowMs = now)
        assertTrue(result.dailyKmFromGps)
        assertEquals(40.0, result.dailyKmUsed, 1.5)
        assertEquals(40.0, result.todayTrackedKm, 0.1)
    }

    @Test
    fun vehiclePresets_matchExpectedServiceIntervals() {
        val presets = com.fuelpulse.app.model.VehiclePresets.all.associateBy { it.name }
        assertEquals(3_500.0, presets.getValue("Scooter").serviceIntervalKm, 0.1)
        assertEquals(4, presets.getValue("Scooter").serviceIntervalMonths)
        assertEquals(4_000.0, presets.getValue("Bike").serviceIntervalKm, 0.1)
        assertEquals(5, presets.getValue("Bike").serviceIntervalMonths)
        assertEquals(10_000.0, presets.getValue("Car").serviceIntervalKm, 0.1)
        assertEquals(12, presets.getValue("Car").serviceIntervalMonths)
    }

    @Test
    fun computeServiceSummary_tracksAndResetsCountdown() {
        val day = 86_400_000L
        val now = 200L * day + 12 * 3_600_000L
        val scooter = Vehicle(
            id = "sc1",
            name = "My Scooter",
            type = VehicleType.SCOOTER,
            tankCapacityLiters = 5.0,
            reserveWarningLiters = 1.0,
            defaultPricePerLiter = 104.2,
            estimatedDailyKm = 20.0,
            fallbackMileageKmpl = 46.0,
            serviceIntervalKm = 3_000.0,
            serviceIntervalMonths = 4
        )
        val oldService = com.fuelpulse.app.model.ServiceLog("s1", "sc1", now - 115 * day, 10_000.0, 1200.0, "Oil")
        val overdue = FuelCalculator.computeServiceSummary(scooter, 13_100.0, listOf(oldService), now)
        assertEquals(com.fuelpulse.app.model.ServiceDueStatus.OVERDUE, overdue.status)
        assertTrue(overdue.kmRemaining < 0)

        // Logging a fresh service resets the countdown cleanly
        val newService = com.fuelpulse.app.model.ServiceLog("s2", "sc1", now, 13_100.0, 1350.0, "Full service")
        val reset = FuelCalculator.computeServiceSummary(scooter, 13_100.0, listOf(oldService, newService), now)
        assertEquals(com.fuelpulse.app.model.ServiceDueStatus.OK, reset.status)
        assertEquals(3_000.0, reset.kmRemaining, 0.1)
        assertEquals(0.0f, reset.kmProgress, 0.001f)
    }

    @Test
    fun computeMonthlyAndYearlySpend_groupsCorrectlyAcrossMonthsAndYears() {
        fun dateMs(year: Int, monthZeroBased: Int, day: Int): Long {
            val cal = java.util.Calendar.getInstance().apply {
                set(year, monthZeroBased, day, 12, 0, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        val entries = listOf(
            FillUpEntry("1", "sc1", dateMs(2027, java.util.Calendar.JANUARY, 5), 1000.0, 15.0, 100.0, false),   // ₹1,500
            FillUpEntry("2", "sc1", dateMs(2027, java.util.Calendar.JANUARY, 20), 1400.0, 10.0, 100.0, true),   // ₹1,000 -> Jan 2027 = ₹2,500
            FillUpEntry("3", "sc1", dateMs(2027, java.util.Calendar.FEBRUARY, 10), 1800.0, 12.0, 100.0, true),  // Feb 2027 = ₹1,200
            FillUpEntry("4", "sc1", dateMs(2026, java.util.Calendar.DECEMBER, 28), 800.0, 8.0, 100.0, true)     // Dec 2026 = ₹800
        )

        val monthly = FuelCalculator.computeMonthlySpend(entries)
        assertEquals(3, monthly.size)
        assertEquals("February 2027", monthly[0].label)
        assertEquals(1200.0, monthly[0].totalCostInr, 0.01)
        assertEquals("January 2027", monthly[1].label)
        assertEquals(2500.0, monthly[1].totalCostInr, 0.01)
        assertEquals(25.0, monthly[1].totalLiters, 0.01)
        assertEquals(2, monthly[1].fillCount)
        assertEquals("December 2026", monthly[2].label)
        assertEquals(800.0, monthly[2].totalCostInr, 0.01)

        val yearly = FuelCalculator.computeYearlySpend(entries)
        assertEquals(2, yearly.size)
        assertEquals(2027, yearly[0].year)
        assertEquals(3700.0, yearly[0].totalCostInr, 0.01)
        assertEquals(37.0, yearly[0].totalLiters, 0.01)
        assertEquals(3, yearly[0].fillCount)
        assertEquals(2, yearly[0].activeMonths)
        assertEquals(2026, yearly[1].year)
        assertEquals(800.0, yearly[1].totalCostInr, 0.01)
        assertEquals(1, yearly[1].activeMonths)
    }
}
