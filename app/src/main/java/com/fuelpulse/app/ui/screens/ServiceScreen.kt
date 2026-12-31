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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.ServiceLog
import com.fuelpulse.app.model.VehicleAnalytics
import com.fuelpulse.app.ui.components.NextServiceProgressCard
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceScreen(
    analytics: VehicleAnalytics,
    serviceLogs: List<ServiceLog>,
    hinglish: Boolean,
    onAddService: (timestampMs: Long, odometerKm: Double, costInr: Double, notes: String) -> Unit,
    onUpdateService: (id: String, timestampMs: Long, odometerKm: Double, costInr: Double, notes: String) -> Unit,
    onDeleteService: (String) -> Unit,
    bottomPadding: PaddingValues
) {
    var showSheet by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<ServiceLog?>(null) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(analytics.vehicle.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = FuelAmber)
                    Text(if (hinglish) "Service Tracker" else "Service Tracker", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                }
                Button(
                    onClick = {
                        editingLog = null
                        showSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Log")
                }
            }
        }

        // Next Service Progress Card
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
                    onLogServiceClick = {
                        editingLog = null
                        showSheet = true
                    }
                )
            }
        }

        // Summary Row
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
                    Text("TOTAL SPENT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹${analytics.serviceSummary.totalServiceSpent.roundToInt()}",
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
                    Text("SERVICES LOGGED", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${serviceLogs.size}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = FuelAmber
                    )
                }
            }
        }

        item {
            Text(
                text = "Service History",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (serviceLogs.isEmpty()) {
            item {
                Text(
                    text = if (hinglish) {
                        "Abhi koi service record nahi hai. Log dabao to countdown reset ho jaayega!"
                    } else {
                        "No services logged yet. Tap Log to record a service and reset your countdown!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            items(serviceLogs, key = { it.id }) { svc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AsphaltCard)
                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                        .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SafeEmerald.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "₹${svc.costInr.roundToInt()} · ${svc.odometerKm.roundToInt()} km",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = FuelCalculator.formatShortDate(svc.timestampMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = FuelAmber
                        )
                        if (svc.notes.isNotBlank()) {
                            Text(
                                text = svc.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = {
                        editingLog = svc
                        showSheet = true
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit service", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDeleteService(svc.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete service", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showSheet) {
        val existing = editingLog
        var selectedDateMs by remember(existing) { mutableLongStateOf(existing?.timestampMs ?: System.currentTimeMillis()) }
        var showDatePicker by remember { mutableStateOf(false) }
        var odoText by remember(existing) {
            mutableStateOf(
                existing?.odometerKm?.roundToInt()?.toString()
                    ?: analytics.currentOdometerKm.roundToInt().toString()
            )
        }
        var costText by remember(existing) { mutableStateOf(existing?.costInr?.roundToInt()?.toString() ?: "") }
        var notesText by remember(existing) { mutableStateOf(existing?.notes ?: "") }

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AsphaltCardHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing != null) "Edit Service Log" else "Log Service & Reset",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${analytics.vehicle.name} · Next due auto-resets (+${analytics.vehicle.serviceIntervalKm.roundToInt()} km / ${analytics.vehicle.serviceIntervalMonths} mo)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SafeEmerald
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AsphaltCard)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick date", tint = FuelAmber, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Service Date", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(FuelCalculator.formatShortDate(selectedDateMs), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text("Change", style = MaterialTheme.typography.labelLarge, color = FuelAmber)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = odoText,
                        onValueChange = { odoText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Odometer (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Cost (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Notes (oil change, filter, brake, etc.)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                Button(
                    onClick = {
                        val odo = odoText.toDoubleOrNull() ?: return@Button
                        val cost = costText.toDoubleOrNull() ?: 0.0
                        if (existing != null) {
                            onUpdateService(existing.id, selectedDateMs, odo, cost, notesText)
                        } else {
                            onAddService(selectedDateMs, odo, cost, notesText)
                        }
                        showSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = if (existing != null) "Save Changes" else "Save Service & Reset Countdown",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        if (showDatePicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMs)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        dpState.selectedDateMillis?.let { selectedDateMs = it }
                        showDatePicker = false
                    }) { Text("OK", color = FuelAmber) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = TextSecondary) }
                }
            ) {
                DatePicker(state = dpState)
            }
        }
    }
}
