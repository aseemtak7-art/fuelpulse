package com.fuelpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.RefuelStatus
import com.fuelpulse.app.model.Vehicle
import com.fuelpulse.app.model.VehicleAnalytics
import com.fuelpulse.app.model.VehicleType
import com.fuelpulse.app.ui.components.FuelGaugeCluster
import com.fuelpulse.app.ui.components.MileageTrendChart
import com.fuelpulse.app.ui.components.NextServiceProgressCard
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.LowCaution
import com.fuelpulse.app.ui.theme.ReserveRed
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    vehicles: List<Vehicle>,
    activeVehicleId: String,
    analytics: VehicleAnalytics,
    liveOdometerKm: Double = analytics.currentOdometerKm,
    liveRiding: Boolean = false,
    liveTripKm: Double = 0.0,
    hinglish: Boolean,
    hasSampleData: Boolean,
    onSelectVehicle: (String) -> Unit,
    onAddFillUpClick: () -> Unit,
    onOpenServiceTab: () -> Unit,
    onUpdateOdometer: (Double) -> Unit,
    onUpdateMileage: (Double?) -> Unit = {},
    onOpenMonthlySpend: () -> Unit = {},
    onResetDemoData: () -> Unit,
    onTestWarning: () -> Unit,
    bottomPadding: PaddingValues
) {
    var showOdoDialog by remember { mutableStateOf(false) }
    var odoInput by remember(analytics.currentOdometerKm) {
        mutableStateOf(analytics.currentOdometerKm.roundToInt().toString())
    }
    var showMileageDialog by remember { mutableStateOf(false) }
    var mileageInput by remember(analytics.averageMileageKmpl, showMileageDialog) {
        val v = analytics.averageMileageKmpl
        val text = if (v % 1.0 == 0.0) v.roundToInt().toString() else "%.1f".format(java.util.Locale.US, v)
        mutableStateOf(text)
    }

    val statusColor = when (analytics.status) {
        RefuelStatus.SAFE -> SafeEmerald
        RefuelStatus.LOW_SOON -> LowCaution
        RefuelStatus.REFUEL_TODAY -> ReserveRed
        RefuelStatus.NEEDS_DATA -> TextMuted
    }
    val statusHeadline = when (analytics.status) {
        RefuelStatus.SAFE -> if (hinglish) "Petrol Safe Hai" else "Fuel Level Safe"
        RefuelStatus.LOW_SOON -> if (hinglish) "Jaldi Petrol Bharwa Lo" else "Plan Refuel Soon"
        RefuelStatus.REFUEL_TODAY -> if (hinglish) "Aaj Petrol Bharwa Lo!" else "Refuel Today!"
        RefuelStatus.NEEDS_DATA -> if (hinglish) "Pehla Fill-Up Add Karo" else "Log Your First Fill-Up"
    }
    val statusSubtitle = when (analytics.status) {
        RefuelStatus.SAFE -> if (hinglish) {
            "Andazit refuel din: ${FuelCalculator.formatWarningDay(analytics.predictedRefuelDateMs)}"
        } else {
            "Predicted refuel: ${FuelCalculator.formatWarningDay(analytics.predictedRefuelDateMs)}"
        }
        RefuelStatus.LOW_SOON -> if (hinglish) {
            "~${analytics.remainingKm.roundToInt()} km bacha (alert: ${analytics.vehicle.reserveWarningKm.roundToInt()} km) · Target: ${FuelCalculator.formatWarningDay(analytics.predictedRefuelDateMs)}"
        } else {
            "~${analytics.remainingKm.roundToInt()} km left (alert at ${analytics.vehicle.reserveWarningKm.roundToInt()} km) · Target: ${FuelCalculator.formatWarningDay(analytics.predictedRefuelDateMs)}"
        }
        RefuelStatus.REFUEL_TODAY -> if (hinglish) {
            "Sirf ~${analytics.remainingKm.roundToInt()} km bacha hai (alert: ${analytics.vehicle.reserveWarningKm.roundToInt()} km · avg ${"%.1f".format(analytics.averageMileageKmpl)} km/L)!"
        } else {
            "Only ~${analytics.remainingKm.roundToInt()} km left (alert set at ${analytics.vehicle.reserveWarningKm.roundToInt()} km · ${"%.1f".format(analytics.averageMileageKmpl)} km/L avg)"
        }
        RefuelStatus.NEEDS_DATA -> if (hinglish) {
            "Aaj ka meter (km) aur petrol daal ke tracking shuru karo"
        } else {
            "Add today's odometer & fuel log to start tracking"
        }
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
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "OFFLINE · ROOM DB",
                        style = MaterialTheme.typography.labelSmall,
                        color = FuelAmber
                    )
                    Text(
                        text = "FuelPulse",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(AsphaltCardHigh)
                        .border(1.dp, FuelAmber.copy(alpha = 0.45f), CircleShape)
                        .clickable { onTestWarning() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Test warning alert",
                        tint = FuelAmber,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        if (hasSampleData) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AsphaltCardHigh)
                        .border(1.dp, FuelAmber.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hinglish) "Sample logs loaded (Room DB)" else "Sample logs loaded (Room DB)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    TextButton(onClick = onResetDemoData) {
                        Text(
                            text = if (hinglish) "Start Fresh" else "Clear Sample",
                            style = MaterialTheme.typography.labelLarge,
                            color = FuelAmber
                        )
                    }
                }
            }
        }

        // Active Vehicle Switcher
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(vehicles, key = { it.id }) { v ->
                    val selected = v.id == activeVehicleId
                    val icon = when (v.type) {
                        VehicleType.BIKE -> Icons.AutoMirrored.Rounded.DirectionsBike
                        VehicleType.SCOOTER -> Icons.Rounded.TwoWheeler
                        VehicleType.CAR -> Icons.Rounded.DirectionsCar
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) FuelAmber else AsphaltCard)
                            .border(
                                1.dp,
                                if (selected) FuelAmber else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(50)
                            )
                            .clickable { onSelectVehicle(v.id) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) AsphaltBg else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = v.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) AsphaltBg else TextPrimary
                        )
                    }
                }
            }
        }

        // Key Metrics Grid (Odometer, Avg Mileage, Monthly Fuel Cost, Next Refuel)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = if (liveRiding) "ODOMETER · GPS LIVE" else "CURRENT ODOMETER",
                        value = if (liveRiding) {
                            "${"%.1f".format(liveOdometerKm)}"
                        } else {
                            "${liveOdometerKm.roundToInt()}"
                        },
                        unit = if (liveRiding) {
                            "+${"%.2f".format(liveTripKm)} km this trip"
                        } else {
                            "km total (tap to update)"
                        },
                        accent = if (liveRiding) SafeEmerald else TextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showOdoDialog = true }
                    )
                    StatTile(
                        label = if (analytics.vehicle.manualMileageKmpl != null) "MILEAGE · MANUAL" else "AVG MILEAGE",
                        value = "${"%.1f".format(analytics.averageMileageKmpl)}",
                        unit = "km / L (tap to set)",
                        accent = FuelAmber,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showMileageDialog = true }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "MONTHLY FUEL COST",
                        value = "₹${analytics.totalSpentThisMonth.roundToInt()}",
                        unit = "${"%.1f".format(analytics.totalLitersThisMonth)} L (tap: Monthly)",
                        accent = SafeEmerald,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenMonthlySpend() }
                    )
                    StatTile(
                        label = "NEXT REFUEL",
                        value = FuelCalculator.formatWarningDay(analytics.predictedRefuelDateMs),
                        unit = "~${"%.0f".format(analytics.dailyKmUsed)} km/day" + if (analytics.dailyKmFromGps) " (GPS)" else "",
                        accent = statusColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Visual "Next Service Due" Progress Card (km & days)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(AsphaltCard)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                NextServiceProgressCard(
                    summary = analytics.serviceSummary,
                    onLogServiceClick = onOpenServiceTab
                )
            }
        }

        // Refuel Warning Banner
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.dp, statusColor.copy(alpha = 0.50f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (analytics.status == RefuelStatus.REFUEL_TODAY || analytics.status == RefuelStatus.LOW_SOON) {
                            Icons.Rounded.Warning
                        } else {
                            Icons.Rounded.LocalGasStation
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = statusColor
                    )
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Digital Fuel Gauge Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(statusColor.copy(alpha = 0.12f), AsphaltCard, AsphaltCard)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FuelGaugeCluster(
                    tankPercent = analytics.tankPercent,
                    remainingKm = analytics.remainingKm,
                    fuelLeftLiters = analytics.estimatedFuelLeftLiters,
                    tankCapacityLiters = analytics.vehicle.tankCapacityLiters,
                    status = analytics.status
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddFillUpClick,
                        colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Fuel", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { showOdoDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Odo", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Mileage Trend Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(AsphaltCard)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mileage Trend (km/L)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    analytics.bestMileageKmpl?.let { best ->
                        Text(
                            text = "Best: ${"%.1f".format(best)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SafeEmerald
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                MileageTrendChart(
                    items = analytics.historyWithMileage,
                    lineColor = FuelAmber
                )
            }
        }
    }

    if (showOdoDialog) {
        AlertDialog(
            onDismissRequest = { showOdoDialog = false },
            containerColor = AsphaltCardHigh,
            title = { Text("Update Current Odometer", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Updates both remaining fuel estimate and Next Service Due progress.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = odoInput,
                        onValueChange = { odoInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        singleLine = true,
                        label = { Text("Current km") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FuelAmber,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = FuelAmber
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        odoInput.toDoubleOrNull()?.let { if (it > 0) onUpdateOdometer(it) }
                        showOdoDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg)
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showOdoDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showMileageDialog) {
        val parsedMileage = mileageInput.toDoubleOrNull()
        val isValidMileage = parsedMileage != null && parsedMileage in 3.0..150.0
        AlertDialog(
            onDismissRequest = { showMileageDialog = false },
            containerColor = AsphaltCardHigh,
            title = {
                Text(
                    text = if (hinglish) "Mileage Set Karo (km/L)" else "Set Mileage (km/L)",
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hinglish) {
                            "1 liter mein aapki gaadi kitne km chalti hai (jaise 45). Remaining km aur petrol warning isi ke hisaab se niklenge."
                        } else {
                            "Enter your custom mileage (e.g., 45 km/L). Remaining range and refuel alerts will update immediately."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = mileageInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                            val firstDot = filtered.indexOf('.')
                            mileageInput = if (firstDot >= 0) {
                                filtered.substring(0, firstDot + 1) + filtered.substring(firstDot + 1).replace(".", "")
                            } else {
                                filtered
                            }
                        },
                        singleLine = true,
                        label = { Text("Mileage (km/L)") },
                        placeholder = { Text("45") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FuelAmber,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = FuelAmber
                        )
                    )
                    if (analytics.vehicle.manualMileageKmpl != null) {
                        TextButton(
                            onClick = {
                                onUpdateMileage(null)
                                showMileageDialog = false
                            }
                        ) {
                            Text(
                                text = if (hinglish) "Auto Mileage (Fuel Logs se)" else "Reset to Auto (from Logs)",
                                color = SafeEmerald
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        parsedMileage?.let { onUpdateMileage(it) }
                        showMileageDialog = false
                    },
                    enabled = isValidMileage,
                    colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showMileageDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AsphaltCard)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = unit, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}
