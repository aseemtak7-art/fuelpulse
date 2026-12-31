package com.fuelpulse.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.Vehicle
import com.fuelpulse.app.model.VehiclePresets
import com.fuelpulse.app.model.VehicleType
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
fun GarageScreen(
    vehicles: List<Vehicle>,
    activeVehicleId: String,
    remindersEnabled: Boolean,
    hinglish: Boolean,
    hasSampleData: Boolean,
    onSelectVehicle: (String) -> Unit,
    onAddVehicle: (String, VehicleType, Double, Double, Double, Double, Double, Int) -> Unit,
    onUpdateVehicle: (String, String, VehicleType, Double, Double, Double, Double, Double, Int) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onToggleHinglish: (Boolean) -> Unit,
    onResetDemoData: () -> Unit,
    onTestWarning: () -> Unit,
    bottomPadding: PaddingValues
) {
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var showVehicleDialog by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("VEHICLE PROFILES & SETTINGS", style = MaterialTheme.typography.labelSmall, color = FuelAmber)
                    Text(if (hinglish) "Mera Garage" else "Vehicle Profiles", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                }
                Button(
                    onClick = {
                        editingVehicle = null
                        showVehicleDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Add")
                }
            }
        }

        items(vehicles, key = { it.id }) { v ->
            val selected = v.id == activeVehicleId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) FuelAmber.copy(alpha = 0.14f) else AsphaltCard)
                    .border(
                        1.dp,
                        if (selected) FuelAmber.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.06f),
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelectVehicle(v.id) }
                    .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(v.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active vehicle",
                                tint = SafeEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${v.type.label} · Service every ${v.serviceIntervalKm.roundToInt()} km or ${v.serviceIntervalMonths} mo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FuelAmber
                    )
                    Text(
                        text = "Tank ${v.tankCapacityLiters} L · Reserve ${v.reserveWarningLiters} L · ₹${v.defaultPricePerLiter}/L",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        editingVehicle = v
                        showVehicleDialog = true
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit vehicle", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                if (vehicles.size > 1) {
                    IconButton(
                        onClick = { onDeleteVehicle(v.id) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete vehicle", tint = ReserveRed.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // Settings Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AsphaltCard)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (hinglish) "Refuel Day Alert" else "Refuel Day Notification", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (hinglish) "Phone restart ke baad bhi alert active rehta hai" else "Auto-alert on reserve day (reboot-safe)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = remindersEnabled,
                        onCheckedChange = onToggleReminders,
                        colors = SwitchDefaults.colors(checkedThumbColor = AsphaltBg, checkedTrackColor = FuelAmber)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = FuelAmber, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("App Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(if (hinglish) "Hinglish" else "English", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Switch(
                        checked = hinglish,
                        onCheckedChange = onToggleHinglish,
                        colors = SwitchDefaults.colors(checkedThumbColor = AsphaltBg, checkedTrackColor = FuelAmber)
                    )
                }

                OutlinedButton(
                    onClick = onTestWarning,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = FuelAmber, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.size(8.dp))
                    Text(if (hinglish) "Test Warning Notification Bhejo" else "Send Test Warning Notification", color = FuelAmber)
                }

                if (hasSampleData) {
                    OutlinedButton(
                        onClick = onResetDemoData,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ReserveRed, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.size(8.dp))
                        Text(if (hinglish) "Sample Logs Hatao (Start Fresh)" else "Clear Sample Logs", color = ReserveRed)
                    }
                }
            }
        }
    }

    if (showVehicleDialog) {
        val existing = editingVehicle
        var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
        var type by remember(existing) { mutableStateOf(existing?.type ?: VehicleType.SCOOTER) }
        var tank by remember(existing) { mutableStateOf(existing?.tankCapacityLiters?.toString() ?: "5.0") }
        var reserve by remember(existing) { mutableStateOf(existing?.reserveWarningLiters?.toString() ?: "1.0") }
        var daily by remember(existing) { mutableStateOf(existing?.estimatedDailyKm?.toString() ?: "25") }
        var price by remember(existing) { mutableStateOf(existing?.defaultPricePerLiter?.toString() ?: "104.2") }
        var svcKm by remember(existing) { mutableStateOf(existing?.serviceIntervalKm?.roundToInt()?.toString() ?: "3500") }
        var svcMonths by remember(existing) { mutableStateOf(existing?.serviceIntervalMonths?.toString() ?: "4") }

        AlertDialog(
            onDismissRequest = { showVehicleDialog = false },
            containerColor = AsphaltCardHigh,
            title = { Text(if (existing != null) "Edit Vehicle" else "Add Vehicle Profile", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existing == null) {
                        Text("Quick Presets", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VehiclePresets.all) { preset ->
                                FilterChip(
                                    selected = name == preset.name,
                                    onClick = {
                                        name = preset.name
                                        type = preset.type
                                        tank = preset.tankCapacityLiters.toString()
                                        reserve = preset.reserveWarningLiters.toString()
                                        svcKm = preset.serviceIntervalKm.roundToInt().toString()
                                        svcMonths = preset.serviceIntervalMonths.toString()
                                    },
                                    label = { Text(preset.name, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FuelAmber,
                                        selectedLabelColor = AsphaltBg
                                    )
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Vehicle Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VehicleType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FuelAmber,
                                    selectedLabelColor = AsphaltBg
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = svcKm,
                            onValueChange = { svcKm = it.filter { c -> c.isDigit() } },
                            label = { Text("Service km") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = svcMonths,
                            onValueChange = { svcMonths = it.filter { c -> c.isDigit() } },
                            label = { Text("Months") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tank,
                            onValueChange = { tank = it },
                            label = { Text("Tank (L)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = reserve,
                            onValueChange = { reserve = it },
                            label = { Text("Warn (L)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = daily,
                            onValueChange = { daily = it },
                            label = { Text("km/day") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it },
                            label = { Text("₹/L") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val tk = tank.toDoubleOrNull() ?: 5.0
                            val rs = reserve.toDoubleOrNull() ?: 1.0
                            val dl = daily.toDoubleOrNull() ?: 25.0
                            val pr = price.toDoubleOrNull() ?: 104.2
                            val sk = svcKm.toDoubleOrNull() ?: 3_500.0
                            val sm = svcMonths.toIntOrNull() ?: 5
                            if (existing != null) {
                                onUpdateVehicle(existing.id, name, type, tk, rs, dl, pr, sk, sm)
                            } else {
                                onAddVehicle(name, type, tk, rs, dl, pr, sk, sm)
                            }
                            showVehicleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg)
                ) { Text(if (existing != null) "Save" else "Add") }
            },
            dismissButton = {
                TextButton(onClick = { showVehicleDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
