package com.fuelpulse.app.tracking

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.fuelpulse.app.MainActivity
import com.fuelpulse.app.R
import com.fuelpulse.app.data.FuelRepository
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.RefuelStatus
import com.fuelpulse.app.model.TripLog
import com.fuelpulse.app.notifications.RefuelReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class LiveRideState(
    val isServiceRunning: Boolean = false,
    val isRidingDetected: Boolean = false,
    val currentSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val currentTripKm: Double = 0.0,
    val flushedTripKm: Double = 0.0,
    val liveOdometerKm: Double? = null,
    val tripDurationSec: Long = 0L,
    val gpsAccuracyMeters: Float? = null,
    val stopCountdownSec: Int? = null,
    val lastSavedSummary: String? = null,
    val gpsError: String? = null
)

object RideTrackerBus {
    private val _state = MutableStateFlow(LiveRideState())
    val state: StateFlow<LiveRideState> = _state.asStateFlow()

    private val _tripSavedEvent = MutableStateFlow(0L)
    val tripSavedEvent: StateFlow<Long> = _tripSavedEvent.asStateFlow()

    fun update(transform: (LiveRideState) -> LiveRideState) {
        _state.update(transform)
    }

    fun notifyTripSaved() {
        _tripSavedEvent.value = System.currentTimeMillis()
    }
}

class AutoRideTrackerService : Service(), LocationListener, SensorEventListener {

    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager
    private var motionSensor: Sensor? = null
    private var isLinearAccelSensor = false
    private var lastMotionTimestampMs = 0L
    private lateinit var repo: FuelRepository

    private var lastLocation: Location? = null
    private var consecutiveMovingSamples = 0
    private var rideActive = false
    private var rideStartMs = 0L
    private var lastMovingMs = 0L
    private var tripDistanceMeters = 0.0
    private var flushedTripMeters = 0.0
    private var activeTripVehicleId: String? = null
    private var latestKnownOdometerKm: Double? = null
    private var lowFuelNotifiedThisTrip = false
    private var maxSpeedKmh = 0.0
    private var speedSumKmh = 0.0
    private var speedSamples = 0
    private var autoDetectedCurrentTrip = true

    override fun onCreate() {
        super.onCreate()
        repo = FuelRepository(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val linear = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (linear != null) {
            motionSensor = linear
            isLinearAccelSensor = true
        } else {
            motionSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            isLinearAccelSensor = false
        }
        ensureChannel()
    }

    private fun resolveActiveVehicleId(): String {
        val vehicles = repo.loadVehicles()
        return repo.loadActiveVehicleId()
            ?.takeIf { id -> vehicles.any { it.id == id } }
            ?: vehicles.first().id
    }

    private fun beginRideSession(autoDetected: Boolean, now: Long, initialSpeedKmh: Double) {
        rideActive = true
        autoDetectedCurrentTrip = autoDetected
        rideStartMs = now
        lastMovingMs = now
        tripDistanceMeters = 0.0
        flushedTripMeters = 0.0
        lowFuelNotifiedThisTrip = false
        val targetId = resolveActiveVehicleId()
        activeTripVehicleId = targetId
        latestKnownOdometerKm = repo.loadManualOdometer(targetId)
        maxSpeedKmh = initialSpeedKmh
        speedSumKmh = initialSpeedKmh
        speedSamples = if (initialSpeedKmh > 0.0) 1 else 0
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                finalizeTripIfWorthSaving(minKm = 0.15)
                stopTrackingAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SAVE_NOW -> {
                finalizeTripIfWorthSaving(minKm = 0.05)
                updateNotification()
                return START_STICKY
            }
            ACTION_DISCARD -> {
                val targetId = activeTripVehicleId
                if (rideActive && targetId != null && flushedTripMeters > 0.0) {
                    val restored = repo.rollbackOdometer(targetId, flushedTripMeters / 1000.0)
                    latestKnownOdometerKm = restored
                    RideTrackerBus.update {
                        it.copy(lastSavedSummary = "Trip discarded · Odo: ${restored.roundToInt()} km")
                    }
                }
                resetTripCounters()
                updateNotification()
                return START_STICKY
            }
            ACTION_MANUAL_START -> {
                if (!rideActive) {
                    lastLocation = null
                    beginRideSession(autoDetected = false, now = System.currentTimeMillis(), initialSpeedKmh = 0.0)
                }
            }
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startMotionSensor()
        startGpsUpdates()
        RideTrackerBus.update {
            it.copy(
                isServiceRunning = true,
                isRidingDetected = rideActive,
                gpsError = null
            )
        }
        return START_STICKY
    }

    private fun startMotionSensor() {
        val sensor = motionSensor ?: return
        runCatching {
            sensorManager.unregisterListener(this)
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun stopMotionSensor() {
        runCatching { sensorManager.unregisterListener(this) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val x = event.values.getOrNull(0) ?: return
        val y = event.values.getOrNull(1) ?: return
        val z = event.values.getOrNull(2) ?: return
        val mag = sqrt(x * x + y * y + z * z)
        val isMoving = if (isLinearAccelSensor) {
            mag >= 0.45f
        } else {
            abs(mag - SensorManager.GRAVITY_EARTH) >= 0.65f
        }
        if (isMoving) {
            lastMotionTimestampMs = System.currentTimeMillis()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startGpsUpdates() {
        val hasFine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine) {
            RideTrackerBus.update { it.copy(gpsError = "Location permission missing") }
            return
        }
        runCatching {
            locationManager.removeUpdates(this)
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                // Fast 1-second, 0m polling so rides turn on right away even if toggled on while already moving
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1_000L,
                    0f,
                    this
                )
                val cached = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                if (cached != null && System.currentTimeMillis() - cached.time <= 5_000L) {
                    lastLocation = cached
                }
            } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2_000L,
                    0f,
                    this
                )
            } else {
                RideTrackerBus.update { it.copy(gpsError = "Turn on phone GPS / Location") }
            }
        }.onFailure { err ->
            RideTrackerBus.update { it.copy(gpsError = err.message ?: "GPS unavailable") }
        }
    }

    override fun onLocationChanged(location: Location) {
        val now = System.currentTimeMillis()
        val accuracy = if (location.hasAccuracy()) location.accuracy else 999f
        val isGpsProvider = location.provider == LocationManager.GPS_PROVIDER

        val prev = lastLocation
        if (prev != null && location.time > 0L && prev.time > 0L && location.time <= prev.time) {
            return
        }

        var stepMeters = 0.0
        var dtSec = 0.0
        if (prev != null) {
            stepMeters = prev.distanceTo(location).toDouble()
            dtSec = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.0)
        }

        val hasDoppler = location.hasSpeed()
        val dopplerMps = if (hasDoppler) location.speed else 0f
        val hasSpeedAcc = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasSpeedAccuracy()
        val speedAccMps = if (hasSpeedAcc) location.speedAccuracyMetersPerSecond else 999f

        val speedKmh = FuelCalculator.resolveSpeedKmh(
            hasDopplerSpeed = hasDoppler,
            dopplerSpeedMps = dopplerMps,
            hasSpeedAccuracy = hasSpeedAcc,
            speedAccuracyMps = speedAccMps,
            stepMeters = stepMeters,
            dtSec = dtSec,
            accuracyMeters = accuracy
        )

        // Smart meter-free auto-ride trigger: instant at >=15 km/h, fast 2-fix trigger at >=12 km/h or (>=5 km/h + motion sensor)
        if (!rideActive) {
            val isGoodCandidate = isGpsProvider &&
                accuracy <= FuelCalculator.AUTO_START_MAX_ACCURACY_METERS &&
                speedKmh >= FuelCalculator.RIDE_START_SPEED_KMH &&
                (!hasSpeedAcc || speedAccMps <= FuelCalculator.AUTO_START_MAX_SPEED_ACCURACY_MPS || speedKmh >= FuelCalculator.RIDE_FAST_START_SPEED_KMH)

            if (isGoodCandidate) {
                consecutiveMovingSamples++
                val sensorAvailable = motionSensor != null
                val motionRecent = (now - lastMotionTimestampMs) <= FuelCalculator.MOTION_WINDOW_MS
                if (FuelCalculator.shouldConfirmAutoRideStart(
                        isGpsProvider = isGpsProvider,
                        accuracyMeters = accuracy,
                        speedKmh = speedKmh,
                        hasSpeedAccuracy = hasSpeedAcc,
                        speedAccuracyMps = speedAccMps,
                        consecutiveSamples = consecutiveMovingSamples,
                        motionSensorAvailable = sensorAvailable,
                        motionDetectedRecently = motionRecent
                    )
                ) {
                    beginRideSession(autoDetected = true, now = now, initialSpeedKmh = speedKmh)
                }
            } else {
                consecutiveMovingSamples = 0
            }
        } else {
            val movingFastEnough = speedKmh >= FuelCalculator.RIDE_STOP_SPEED_KMH
            val acceptStep = prev != null &&
                movingFastEnough &&
                FuelCalculator.shouldAcceptGpsStep(accuracy, stepMeters, speedKmh)
            if (acceptStep) {
                tripDistanceMeters += stepMeters
                maxSpeedKmh = max(maxSpeedKmh, speedKmh)
                speedSumKmh += speedKmh
                speedSamples++
                maybeFlushLiveOdometer(now)
            }

            if (movingFastEnough) {
                lastMovingMs = now
            }

            val idleSec = ((now - lastMovingMs) / 1000L).toInt()
            val countdown = if (idleSec >= 10) {
                (AUTO_STOP_IDLE_SEC - idleSec).coerceAtLeast(0)
            } else null

            if (idleSec >= AUTO_STOP_IDLE_SEC) {
                finalizeTripIfWorthSaving(minKm = 0.2)
            }

            val durSec = if (rideActive) ((now - rideStartMs) / 1000L).coerceAtLeast(0L) else 0L
            val unflushedKm = FuelCalculator.computeOdometerFlushDeltaKm(tripDistanceMeters, flushedTripMeters)
            val liveOdo = latestKnownOdometerKm?.let { it + unflushedKm }
            RideTrackerBus.update {
                it.copy(
                    isServiceRunning = true,
                    isRidingDetected = rideActive,
                    currentSpeedKmh = speedKmh,
                    maxSpeedKmh = maxSpeedKmh,
                    currentTripKm = tripDistanceMeters / 1000.0,
                    flushedTripKm = flushedTripMeters / 1000.0,
                    liveOdometerKm = if (rideActive) liveOdo else null,
                    tripDurationSec = durSec,
                    gpsAccuracyMeters = accuracy,
                    stopCountdownSec = countdown,
                    gpsError = null
                )
            }
            lastLocation = location
            updateNotification()
            return
        }

        lastLocation = location
        RideTrackerBus.update {
            it.copy(
                isServiceRunning = true,
                isRidingDetected = false,
                currentSpeedKmh = if (accuracy <= FuelCalculator.MAX_GPS_ACCURACY_METERS) speedKmh else 0.0,
                gpsAccuracyMeters = accuracy,
                stopCountdownSec = null,
                gpsError = null
            )
        }
        updateNotification()
    }

    private fun maybeFlushLiveOdometer(now: Long) {
        val pendingMeters = tripDistanceMeters - flushedTripMeters
        if (pendingMeters < FuelCalculator.ODOMETER_FLUSH_STEP_METERS) return

        val targetId = activeTripVehicleId ?: resolveActiveVehicleId().also { activeTripVehicleId = it }
        val deltaKm = FuelCalculator.computeOdometerFlushDeltaKm(tripDistanceMeters, flushedTripMeters)
        if (deltaKm <= 0.0) return

        val updatedOdo = repo.incrementOdometer(targetId, deltaKm)
        flushedTripMeters = tripDistanceMeters
        latestKnownOdometerKm = updatedOdo

        // Live km-based low-fuel warning as soon as remaining range crosses the threshold mid-ride
        if (!lowFuelNotifiedThisTrip && repo.isRemindersEnabled()) {
            val activeVehicle = repo.loadVehicles().firstOrNull { it.id == targetId } ?: return
            val analytics = FuelCalculator.analyze(
                vehicle = activeVehicle,
                entries = repo.loadEntries(),
                manualOdometerKm = updatedOdo,
                trips = repo.loadTrips(),
                nowMs = now
            )
            if (analytics.status == RefuelStatus.REFUEL_TODAY) {
                lowFuelNotifiedThisTrip = true
                val warnKm = activeVehicle.reserveWarningKm.roundToInt()
                val body = if (repo.isHinglish()) {
                    "Sirf ~${analytics.remainingKm.roundToInt()} km bacha hai (alert: $warnKm km) · Odo: ${updatedOdo.roundToInt()} km. Petrol bharwa lo!"
                } else {
                    "Only ~${analytics.remainingKm.roundToInt()} km left (alert at $warnKm km) · Odo: ${updatedOdo.roundToInt()} km. Time to refuel!"
                }
                RefuelReminderScheduler.showNotificationNow(
                    this,
                    "Petrol Warning: ${activeVehicle.name}",
                    body
                )
            }
        }
    }

    private fun finalizeTripIfWorthSaving(minKm: Double) {
        val distKm = tripDistanceMeters / 1000.0
        val remainingDeltaKm = FuelCalculator.computeOdometerFlushDeltaKm(tripDistanceMeters, flushedTripMeters)
        val activeId = activeTripVehicleId ?: resolveActiveVehicleId()

        if (rideActive && distKm >= minKm) {
            val vehicles = repo.loadVehicles()
            val targetId = activeId.takeIf { id -> vehicles.any { it.id == id } } ?: vehicles.first().id
            val now = System.currentTimeMillis()
            val avgSpeed = if (speedSamples > 0) speedSumKmh / speedSamples else 0.0
            val trip = TripLog(
                id = "trip_$now",
                vehicleId = targetId,
                startTimeMs = rideStartMs,
                endTimeMs = now,
                distanceKm = distKm,
                maxSpeedKmh = maxSpeedKmh,
                avgSpeedKmh = avgSpeed,
                autoDetected = autoDetectedCurrentTrip
            )
            val newOdo = repo.saveTripAndFlushRemainingOdometer(trip, remainingDeltaKm)
            flushedTripMeters = tripDistanceMeters
            latestKnownOdometerKm = newOdo
            val activeVehicle = vehicles.firstOrNull { it.id == targetId }
            if (activeVehicle != null) {
                val analytics = FuelCalculator.analyze(
                    vehicle = activeVehicle,
                    entries = repo.loadEntries(),
                    manualOdometerKm = newOdo,
                    trips = repo.loadTrips(),
                    nowMs = now
                )
                RefuelReminderScheduler.scheduleForAnalytics(
                    this,
                    analytics,
                    repo.isRemindersEnabled(),
                    repo.isHinglish()
                )
                if (analytics.status == RefuelStatus.REFUEL_TODAY && repo.isRemindersEnabled() && !lowFuelNotifiedThisTrip) {
                    val warnKm = activeVehicle.reserveWarningKm.roundToInt()
                    val body = if (repo.isHinglish()) {
                        "Trip saved (+${"%.2f".format(distKm)} km · Odo: ${newOdo.roundToInt()} km). Sirf ~${analytics.remainingKm.roundToInt()} km bacha (alert: $warnKm km)!"
                    } else {
                        "Trip saved (+${"%.2f".format(distKm)} km · Odo: ${newOdo.roundToInt()} km). Only ~${analytics.remainingKm.roundToInt()} km left (alert at $warnKm km)!"
                    }
                    RefuelReminderScheduler.showNotificationNow(
                        this,
                        "Petrol Warning: ${activeVehicle.name}",
                        body
                    )
                }
            }
            RideTrackerBus.update {
                it.copy(lastSavedSummary = "Auto-saved +${"%.2f".format(distKm)} km · Odo: ${newOdo.roundToInt()} km")
            }
            RideTrackerBus.notifyTripSaved()
        } else if (rideActive && remainingDeltaKm > 0.0) {
            // Preserve real movement on the odometer even if the short stop stayed below TripLog minKm
            val newOdo = repo.incrementOdometer(activeId, remainingDeltaKm)
            flushedTripMeters = tripDistanceMeters
            latestKnownOdometerKm = newOdo
        }
        resetTripCounters()
    }

    private fun resetTripCounters() {
        rideActive = false
        consecutiveMovingSamples = 0
        tripDistanceMeters = 0.0
        flushedTripMeters = 0.0
        activeTripVehicleId = null
        lowFuelNotifiedThisTrip = false
        maxSpeedKmh = 0.0
        speedSumKmh = 0.0
        speedSamples = 0
        RideTrackerBus.update {
            it.copy(
                isRidingDetected = false,
                currentTripKm = 0.0,
                flushedTripKm = 0.0,
                liveOdometerKm = null,
                tripDurationSec = 0L,
                maxSpeedKmh = 0.0,
                stopCountdownSec = null
            )
        }
    }

    private fun stopTrackingAndSelf() {
        stopMotionSensor()
        runCatching { locationManager.removeUpdates(this) }
        RideTrackerBus.update {
            LiveRideState(
                isServiceRunning = false,
                lastSavedSummary = it.lastSavedSummary
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Auto Ride GPS Tracker",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live speedometer and automatic trip distance tracking."
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AutoRideTrackerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val st = RideTrackerBus.state.value
        val title = if (rideActive) {
            "Riding · ${st.currentSpeedKmh.roundToInt()} km/h"
        } else {
            "FuelPulse Auto-Ride Ready"
        }
        val text = if (rideActive) {
            val odoPart = st.liveOdometerKm?.let { " · Odo: ${it.roundToInt()} km" } ?: ""
            "Trip: ${"%.2f".format(tripDistanceMeters / 1000.0)} km$odoPart"
        } else {
            "Ready · auto-starts as soon as your vehicle moves"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_fuel)
            .setColor(0xFFF59E0B.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    override fun onDestroy() {
        super.onDestroy()
        stopMotionSensor()
        runCatching { locationManager.removeUpdates(this) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "fuelpulse_auto_ride_gps"
        private const val NOTIFICATION_ID = 2002
        private const val AUTO_STOP_IDLE_SEC = 180 // 3 minutes stopped = trip saved

        const val ACTION_START = "com.fuelpulse.app.action.START_TRACKING"
        const val ACTION_MANUAL_START = "com.fuelpulse.app.action.MANUAL_START"
        const val ACTION_SAVE_NOW = "com.fuelpulse.app.action.SAVE_NOW"
        const val ACTION_DISCARD = "com.fuelpulse.app.action.DISCARD"
        const val ACTION_STOP = "com.fuelpulse.app.action.STOP_TRACKING"

        fun start(context: Context, manualStart: Boolean = false) {
            val intent = Intent(context, AutoRideTrackerService::class.java).apply {
                action = if (manualStart) ACTION_MANUAL_START else ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, AutoRideTrackerService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
