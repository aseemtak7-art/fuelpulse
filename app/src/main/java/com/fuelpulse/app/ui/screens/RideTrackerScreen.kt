package com.fuelpulse.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.TripLog
import com.fuelpulse.app.tracking.LiveRideState
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.ReserveRed
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun RideTrackerScreen(
    vehicleName: String,
    currentOdometerKm: Double,
    dailyKmUsed: Double,
    dailyKmFromGps: Boolean,
    todayTrackedKm: Double,
    autoTrackingEnabled: Boolean,
    liveState: LiveRideState,
    trips: List<TripLog>,
    hinglish: Boolean,
    onToggleAutoTracking: (Boolean) -> Unit,
    onStartManualRide: () -> Unit,
    onSaveTripNow: () -> Unit,
    onDiscardTrip: () -> Unit,
    onDeleteTrip: (String) -> Unit,
    bottomPadding: PaddingValues
) {
    val speedFrac by animateFloatAsState(
        targetValue = (liveState.currentSpeedKmh / 140.0).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "spd_arc"
    )

    val badgeColor = when {
        liveState.gpsError != null -> ReserveRed
        liveState.isRidingDetected -> SafeEmerald
        liveState.isServiceRunning -> FuelAmber
        else -> TextMuted
    }
    val badgeText = when {
        liveState.gpsError != null -> liveState.gpsError
        liveState.isRidingDetected && liveState.stopCountdownSec != null ->
            if (hinglish) "Ruke ho · ${liveState.stopCountdownSec}s mein auto-save" else "Stopped · auto-saving in ${liveState.stopCountdownSec}s"
        liveState.isRidingDetected ->
            if (hinglish) "RIDING DETECTED · Auto tracking" else "RIDING DETECTED · Auto tracking"
        liveState.isServiceRunning ->
            if (hinglish) "AUTO-DETECT ON · Gadi chalte hi start" else "AUTO-DETECT READY · Starts as you move"
        else ->
            if (hinglish) "Auto-Ride Tracking OFF" else "Auto-Ride Tracking OFF"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("GPS SPEEDOMETER & AUTO-LOG", style = MaterialTheme.typography.labelSmall, color = FuelAmber)
                Text(if (hinglish) "Live Ride" else "Ride Tracker", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                Text(vehicleName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        // Auto-Ride Master Toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AsphaltCard)
                    .border(
                        1.dp,
                        if (autoTrackingEnabled) SafeEmerald.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hinglish) "Auto Ride Detection" else "Auto Ride Detection",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (hinglish) {
                            "Phone motion + GPS speed (≥5 km/h) se gaadi chalte hi ride turant ON hogi"
                        } else {
                            "Motion sensor + GPS speed (≥5 km/h) starts your ride instantly — no meter wait"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = autoTrackingEnabled,
                    onCheckedChange = onToggleAutoTracking,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AsphaltBg,
                        checkedTrackColor = SafeEmerald
                    )
                )
            }
        }

        // Speedometer Dial Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(badgeColor.copy(alpha = 0.14f), AsphaltCard, AsphaltCard)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeColor.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 18.dp.toPx()
                        val inset = stroke / 2f + 6.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val tl = Offset(inset, inset)
                        drawArc(
                            color = Color.White.copy(alpha = 0.08f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        if (speedFrac > 0.005f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(SafeEmerald, FuelAmber, ReserveRed)
                                ),
                                startAngle = 140f,
                                sweepAngle = 260f * speedFrac,
                                useCenter = false,
                                topLeft = tl,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${liveState.currentSpeedKmh.roundToInt()}",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                        Text("KM / H", style = MaterialTheme.typography.labelSmall, color = FuelAmber)
                        liveState.gpsAccuracyMeters?.let { acc ->
                            Text(
                                text = "GPS ±${acc.roundToInt()} m",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                // Live Trip Metrics Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AsphaltCardHigh)
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniMetric("TRIP", "${"%.2f".format(liveState.currentTripKm)} km")
                    MiniMetric("TIME", formatElapsed(liveState.tripDurationSec))
                    MiniMetric("MAX", "${liveState.maxSpeedKmh.roundToInt()} km/h")
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Auto-Updating Odometer Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (liveState.isRidingDetected) SafeEmerald.copy(alpha = 0.14f) else AsphaltCardHigh
                        )
                        .border(
                            1.dp,
                            if (liveState.isRidingDetected) SafeEmerald.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (liveState.isRidingDetected) {
                                if (hinglish) "AUTO ODOMETER (LIVE)" else "AUTO ODOMETER (LIVE)"
                            } else {
                                if (hinglish) "CURRENT ODOMETER" else "CURRENT ODOMETER"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (liveState.isRidingDetected) SafeEmerald else TextMuted
                        )
                        Text(
                            text = if (hinglish) {
                                "Trip ke saath km apne aap badhta rehta hai"
                            } else {
                                "Auto-syncs every 50m to your odometer"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = if (liveState.isRidingDetected) {
                            "${"%.2f".format(currentOdometerKm)} km"
                        } else {
                            "${currentOdometerKm.roundToInt()} km"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (liveState.isRidingDetected) SafeEmerald else FuelAmber
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!liveState.isRidingDetected) {
                    Button(
                        onClick = onStartManualRide,
                        colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hinglish) "Ride Abhi Start Karo" else "Start Ride Manually")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSaveTripNow,
                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = AsphaltBg),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hinglish) "Save Trip" else "Save Now")
                        }
                        OutlinedButton(
                            onClick = onDiscardTrip,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Discard", color = ReserveRed)
                        }
                    }
                }

                liveState.lastSavedSummary?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(msg, style = MaterialTheme.typography.labelLarge, color = SafeEmerald)
                }
            }
        }

        // Auto-Learned Daily Distance Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(AsphaltCard)
                        .padding(14.dp)
                ) {
                    Text("TODAY (GPS)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${"%.1f".format(todayTrackedKm)} km",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = SafeEmerald
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(AsphaltCard)
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (dailyKmFromGps) "AUTO AVG (GPS)" else "EST. DAILY AVG",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${"%.1f".format(dailyKmUsed)} km/day",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = FuelAmber
                    )
                }
            }
        }

        // Helpful honest note
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AsphaltCardHigh)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = FuelAmber, modifier = Modifier.size(20.dp))
                Text(
                    text = if (hinglish) {
                        "GPS sirf aapke chalaye hue km auto-track karke odometer aur warning date update karta hai. Petrol bharwane par bas ₹ ya Liters Log mein daal dena."
                    } else {
                        "GPS automatically tracks your riding distance and updates the refuel warning date. Just log ₹ or Liters when you actually visit a petrol pump."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Trips list
        item {
            Text(
                text = if (hinglish) "Auto-Tracked Trips (${trips.size})" else "Tracked Trips (${trips.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (trips.isEmpty()) {
            item {
                Text(
                    text = if (hinglish) {
                        "Abhi koi GPS trip save nahi hui. Upar Auto Ride Detection ON karo aur ride pe niklo!"
                    } else {
                        "No GPS trips saved yet. Turn on Auto Ride Detection above to start tracking!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            items(trips, key = { it.id }) { trip ->
                val durMin = ((trip.endTimeMs - trip.startTimeMs) / 60_000L).coerceAtLeast(1L)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AsphaltCard)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SafeEmerald.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "+${"%.2f".format(trip.distanceKm)} km",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (trip.autoDetected) "AUTO" else "MANUAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (trip.autoDetected) SafeEmerald else FuelAmber
                            )
                        }
                        Text(
                            text = "${FuelCalculator.formatShortDate(trip.endTimeMs)} · $durMin min · Max ${trip.maxSpeedKmh.roundToInt()} km/h",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { onDeleteTrip(trip.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete trip", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    }
}

private fun formatElapsed(sec: Long): String {
    val m = sec / 60
    val s = sec % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
