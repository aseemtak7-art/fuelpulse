package com.fuelpulse.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.model.FillUpWithMileage
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.ReserveRed
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private fun formatLogInr(amount: Double): String {
    val nf = NumberFormat.getIntegerInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
    return "₹${nf.format(amount.roundToInt())}"
}

@Composable
fun HistoryScreen(
    vehicleName: String,
    items: List<FillUpWithMileage>,
    hinglish: Boolean,
    onEditEntry: (FillUpEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onExportCsv: () -> Unit,
    onClearAll: () -> Unit,
    bottomPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vehicleName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = FuelAmber
                    )
                    Text(
                        text = if (hinglish) "Petrol Log" else "Fill-Up Log",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                }
                if (items.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onExportCsv) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Export CSV",
                                tint = FuelAmber
                            )
                        }
                        TextButton(onClick = onClearAll) {
                            Text("Clear", color = ReserveRed)
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hinglish) {
                            "Abhi koi petrol entry nahi hai. Add Fuel dabao!"
                        } else {
                            "No petrol logs yet. Tap Add Fuel to start tracking!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(items, key = { it.entry.id }) { row ->
                val e = row.entry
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
                            .background(FuelAmber.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = FuelAmber,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${formatLogInr(e.totalCost)} · ${"%.2f".format(e.liters)} L",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            if (e.isFullTank) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(SafeEmerald.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "FULL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SafeEmerald
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${FuelCalculator.formatShortDate(e.timestampMs)} · ${e.odometerKm.roundToInt()} km" +
                                (row.distanceSincePrevKm?.let { " (+${it.roundToInt()})" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (e.note.isNotBlank()) {
                            Text(text = e.note, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 4.dp)) {
                        Text(
                            text = row.mileageKmpl?.let { "${"%.1f".format(it)}" } ?: "--",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (row.mileageKmpl != null) FuelAmber else TextMuted
                        )
                        Text(
                            text = "km/L",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = { onEditEntry(e) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit entry",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDeleteEntry(e.id) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete entry",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
