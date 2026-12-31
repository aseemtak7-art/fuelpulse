package com.fuelpulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.VehicleAnalytics
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFillUpSheet(
    analytics: VehicleAnalytics,
    editingEntry: FillUpEntry? = null,
    hinglish: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (timestampMs: Long, odometerKm: Double, liters: Double, totalPriceInr: Double, isFullTank: Boolean, note: String) -> Unit
) {
    val isEditing = editingEntry != null
    var selectedDateMs by remember { mutableLongStateOf(editingEntry?.timestampMs ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var odometerText by remember {
        mutableStateOf(
            editingEntry?.odometerKm?.let { "%.0f".format(it) }
                ?: if (analytics.currentOdometerKm > 0) (analytics.currentOdometerKm + 180).roundToInt().toString() else ""
        )
    }
    var litersText by remember {
        mutableStateOf(editingEntry?.liters?.let { "%.2f".format(it) } ?: "4.50")
    }
    var totalPriceText by remember {
        mutableStateOf(editingEntry?.totalCost?.roundToInt()?.toString() ?: "469")
    }
    var isFullTank by remember { mutableStateOf(editingEntry?.isFullTank ?: true) }
    var noteText by remember { mutableStateOf(editingEntry?.note ?: "") }

    val liters = litersText.toDoubleOrNull() ?: 0.0
    val totalPrice = totalPriceText.toDoubleOrNull() ?: 0.0
    val impliedRate = if (liters > 0.0 && totalPrice > 0.0) totalPrice / liters else 0.0
    val newOdo = odometerText.toDoubleOrNull() ?: 0.0
    val distPreview = if (isFullTank && analytics.lastFillOdometerKm > 0 && newOdo > analytics.lastFillOdometerKm && liters > 0.05) {
        val d = newOdo - analytics.lastFillOdometerKm
        if (!isEditing) d / liters else null
    } else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                text = when {
                    isEditing && hinglish -> "Fuel Log Edit Karo"
                    isEditing -> "Edit Fuel Log"
                    hinglish -> "Add Fuel Log"
                    else -> "Add Fuel Log"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(analytics.vehicle.name, style = MaterialTheme.typography.bodyMedium, color = FuelAmber)

            // Date Picker Row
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
                    Text("Date", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(FuelCalculator.formatShortDate(selectedDateMs), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text("Change", style = MaterialTheme.typography.labelLarge, color = FuelAmber)
            }

            OutlinedTextField(
                value = odometerText,
                onValueChange = { odometerText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Odometer Reading (km)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = FuelAmber)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = litersText,
                    onValueChange = { litersText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Fuel Liters (L)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = FuelAmber)
                )
                OutlinedTextField(
                    value = totalPriceText,
                    onValueChange = { totalPriceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Total Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = FuelAmber)
                )
            }

            if (impliedRate > 0.0) {
                Text(
                    text = buildString {
                        append("Rate: ₹${"%.2f".format(impliedRate)}/L")
                        distPreview?.let { m ->
                            if (m in 3.0..150.0) append(" · Est. mileage: ${"%.1f".format(m)} km/L")
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = SafeEmerald
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (hinglish) "Full Tank Refill?" else "Full-to-Full Refill", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = if (hinglish) "Auto mileage calculate karne ke liye best" else "Auto-calculates exact mileage between full refills",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = isFullTank,
                    onCheckedChange = { isFullTank = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = AsphaltBg, checkedTrackColor = SafeEmerald)
                )
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Petrol pump / note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FuelAmber, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = FuelAmber)
            )

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    if (newOdo > 0.0 && liters > 0.05 && totalPrice > 0.0) {
                        onSave(selectedDateMs, newOdo, liters, totalPrice, isFullTank, noteText)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isEditing) "Save Changes" else "Save Fuel Log",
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
