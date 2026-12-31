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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class FuelInputDriver { PRICE, LITERS }

private fun sanitizeDecimal(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val dotIdx = cleaned.indexOf('.')
    if (dotIdx == -1) return cleaned
    return cleaned.substring(0, dotIdx + 1) + cleaned.substring(dotIdx + 1).replace(".", "")
}

private fun formatRupeesClean(value: Double): String {
    if (value <= 0.0) return ""
    return if (abs(value - value.roundToInt()) < 0.01) {
        value.roundToInt().toString()
    } else {
        "%.2f".format(Locale.US, value)
    }
}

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
    val initialRate = editingEntry?.pricePerLiter?.takeIf { it > 0.0 }
        ?: analytics.historyWithMileage.firstOrNull()?.entry?.pricePerLiter?.takeIf { it > 0.0 }
        ?: analytics.vehicle.defaultPricePerLiter.takeIf { it > 0.0 }
        ?: 104.2

    var selectedDateMs by remember { mutableLongStateOf(editingEntry?.timestampMs ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var odometerText by remember {
        mutableStateOf(
            editingEntry?.odometerKm?.let { "%.0f".format(Locale.US, it) }
                ?: if (analytics.currentOdometerKm > 0) analytics.currentOdometerKm.roundToInt().toString() else ""
        )
    }
    var rateText by remember {
        mutableStateOf("%.2f".format(Locale.US, initialRate))
    }
    var totalPriceText by remember {
        mutableStateOf(editingEntry?.let { formatRupeesClean(it.totalCost) } ?: "")
    }
    var litersText by remember {
        mutableStateOf(editingEntry?.liters?.let { "%.2f".format(Locale.US, it) } ?: "")
    }
    var driver by remember { mutableStateOf(FuelInputDriver.PRICE) }
    var isFullTank by remember { mutableStateOf(editingEntry?.isFullTank ?: true) }
    var noteText by remember { mutableStateOf(editingEntry?.note ?: "") }

    val rate = rateText.toDoubleOrNull() ?: 0.0
    val liters = litersText.toDoubleOrNull() ?: 0.0
    val totalPrice = totalPriceText.toDoubleOrNull() ?: 0.0
    val impliedRate = when {
        rate > 0.0 -> rate
        liters > 0.0 && totalPrice > 0.0 -> totalPrice / liters
        else -> 0.0
    }
    val newOdo = odometerText.toDoubleOrNull() ?: 0.0
    val distPreview = if (isFullTank && analytics.lastFillOdometerKm > 0 && newOdo > analytics.lastFillOdometerKm && liters > 0.05) {
        val d = newOdo - analytics.lastFillOdometerKm
        if (!isEditing) d / liters else null
    } else null

    val applyPrice = { raw: String ->
        val clean = sanitizeDecimal(raw)
        totalPriceText = clean
        driver = FuelInputDriver.PRICE
        val p = clean.toDoubleOrNull() ?: 0.0
        val r = rateText.toDoubleOrNull() ?: 0.0
        litersText = if (p > 0.0 && r > 0.0) {
            "%.2f".format(Locale.US, FuelCalculator.rupeesToLiters(p, r))
        } else {
            ""
        }
    }

    val applyLiters = { raw: String ->
        val clean = sanitizeDecimal(raw)
        litersText = clean
        driver = FuelInputDriver.LITERS
        val l = clean.toDoubleOrNull() ?: 0.0
        val r = rateText.toDoubleOrNull() ?: 0.0
        totalPriceText = if (l > 0.0 && r > 0.0) {
            formatRupeesClean(l * r)
        } else {
            ""
        }
    }

    val applyRate = { raw: String ->
        val clean = sanitizeDecimal(raw)
        rateText = clean
        val r = clean.toDoubleOrNull() ?: 0.0
        if (r > 0.0) {
            if (driver == FuelInputDriver.PRICE) {
                val p = totalPriceText.toDoubleOrNull() ?: 0.0
                if (p > 0.0) {
                    litersText = "%.2f".format(Locale.US, FuelCalculator.rupeesToLiters(p, r))
                }
            } else {
                val l = litersText.toDoubleOrNull() ?: 0.0
                if (l > 0.0) {
                    totalPriceText = formatRupeesClean(l * r)
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FuelAmber,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = FuelAmber
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AsphaltCardHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    isEditing && hinglish -> "Fuel Log Edit Karo"
                    isEditing -> "Edit Fuel Log"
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = sanitizeDecimal(it) },
                    label = { Text("Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = applyRate,
                    label = { Text("Rate (₹/L)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = fieldColors
                )
            }

            // Quick INR preset chips for 1-tap pump entry
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(100, 150, 200, 300, 500, 1000)) { amt ->
                    val selected = totalPriceText == amt.toString()
                    FilterChip(
                        selected = selected,
                        onClick = { applyPrice(amt.toString()) },
                        label = { Text("₹$amt") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FuelAmber,
                            selectedLabelColor = AsphaltBg
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = totalPriceText,
                    onValueChange = applyPrice,
                    label = { Text(if (hinglish) "Total ₹ (daalo)" else "Total Price (₹)") },
                    placeholder = { Text("e.g. 150") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = litersText,
                    onValueChange = applyLiters,
                    label = { Text(if (hinglish) "Liters (auto)" else "Fuel Liters (L)") },
                    placeholder = { Text("Auto") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = fieldColors
                )
            }

            if (totalPrice > 0.0 && liters > 0.0 && impliedRate > 0.0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SafeEmerald.copy(alpha = 0.12f))
                        .border(1.dp, SafeEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (hinglish) {
                            "₹${formatRupeesClean(totalPrice)} ÷ ₹${"%.2f".format(Locale.US, impliedRate)}/L = ${"%.2f".format(Locale.US, liters)} L petrol"
                        } else {
                            "₹${formatRupeesClean(totalPrice)} at ₹${"%.2f".format(Locale.US, impliedRate)}/L = ${"%.2f".format(Locale.US, liters)} L filled"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SafeEmerald
                    )
                    distPreview?.let { m ->
                        if (m in 3.0..150.0) {
                            Text(
                                text = if (hinglish) {
                                    "Andazit mileage: ${"%.1f".format(Locale.US, m)} km/L"
                                } else {
                                    "Est. mileage: ${"%.1f".format(Locale.US, m)} km/L"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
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
                colors = fieldColors
            )

            Spacer(modifier = Modifier.height(4.dp))
            val canSave = newOdo > 0.0 && liters > 0.05 && totalPrice > 0.0
            Button(
                onClick = {
                    if (canSave) {
                        onSave(selectedDateMs, newOdo, liters, totalPrice, isFullTank, noteText)
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FuelAmber,
                    contentColor = AsphaltBg,
                    disabledContainerColor = FuelAmber.copy(alpha = 0.35f),
                    disabledContentColor = AsphaltBg.copy(alpha = 0.6f)
                ),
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
