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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.model.FillUpWithMileage
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.ReserveRed
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class FuelHistorySection {
    LOGS,
    MONTHLY,
    YEARLY
}

private fun formatInr(amount: Double): String {
    val nf = NumberFormat.getIntegerInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
    return "₹${nf.format(amount.roundToInt())}"
}

@Composable
fun HistoryScreen(
    vehicleName: String,
    items: List<FillUpWithMileage>,
    hinglish: Boolean,
    initialSection: FuelHistorySection = FuelHistorySection.LOGS,
    sectionTriggerKey: Int = 0,
    onEditEntry: (FillUpEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onExportCsv: () -> Unit,
    onClearAll: () -> Unit,
    bottomPadding: PaddingValues
) {
    var section by remember(initialSection, sectionTriggerKey) { mutableStateOf(initialSection) }
    val rawEntries = remember(items) { items.map { it.entry } }
    val monthlyList = remember(rawEntries) { FuelCalculator.computeMonthlySpend(rawEntries) }
    val yearlyList = remember(rawEntries) { FuelCalculator.computeYearlySpend(rawEntries) }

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
                        text = when (section) {
                            FuelHistorySection.LOGS -> if (hinglish) "Petrol Log" else "Fill-Up Log"
                            FuelHistorySection.MONTHLY -> if (hinglish) "Monthly Petrol" else "Monthly Spend"
                            FuelHistorySection.YEARLY -> if (hinglish) "Yearly Petrol" else "Yearly Spend"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                }
                if (items.isNotEmpty() && section == FuelHistorySection.LOGS) {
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

        // Section Switcher: Logs | Monthly | Yearly
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AsphaltCard)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SectionChip(
                    label = if (hinglish) "Logs" else "Logs",
                    selected = section == FuelHistorySection.LOGS,
                    onClick = { section = FuelHistorySection.LOGS },
                    modifier = Modifier.weight(1f)
                )
                SectionChip(
                    label = if (hinglish) "Monthly" else "Monthly",
                    selected = section == FuelHistorySection.MONTHLY,
                    onClick = { section = FuelHistorySection.MONTHLY },
                    modifier = Modifier.weight(1f)
                )
                SectionChip(
                    label = if (hinglish) "Yearly" else "Yearly",
                    selected = section == FuelHistorySection.YEARLY,
                    onClick = { section = FuelHistorySection.YEARLY },
                    modifier = Modifier.weight(1f)
                )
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
                            "Abhi koi petrol entry nahi hai. Add Fuel se entry daalte hi Monthly aur Yearly total dikhega!"
                        } else {
                            "No petrol logs yet. Add a fill-up to see Monthly and Yearly totals!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            when (section) {
                FuelHistorySection.LOGS -> {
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
                                        text = "${formatInr(e.totalCost)} · ${"%.2f".format(e.liters)} L",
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

                FuelHistorySection.MONTHLY -> {
                    val grandTotal = monthlyList.sumOf { it.totalCostInr }
                    val grandLiters = monthlyList.sumOf { it.totalLiters }
                    val maxMonthSpend = monthlyList.maxOfOrNull { it.totalCostInr }?.coerceAtLeast(1.0) ?: 1.0
                    val avgPerMonth = if (monthlyList.isNotEmpty()) grandTotal / monthlyList.size else 0.0

                    item {
                        SpendHeroCard(
                            eyebrow = if (hinglish) "MONTHLY TOTAL (${monthlyList.size} MAHINE)" else "ALL MONTHS (${monthlyList.size})",
                            totalText = formatInr(grandTotal),
                            detailText = if (hinglish) {
                                "${"%.1f".format(grandLiters)} L total · Avg ${formatInr(avgPerMonth)}/mahina"
                            } else {
                                "${"%.1f".format(grandLiters)} L total · Avg ${formatInr(avgPerMonth)}/month"
                            },
                            accent = FuelAmber
                        )
                    }

                    items(monthlyList, key = { "${it.year}_${it.monthZeroBased}" }) { m ->
                        val fraction = (m.totalCostInr / maxMonthSpend).toFloat().coerceIn(0.04f, 1f)
                        SpendBreakdownCard(
                            title = m.label,
                            subtitle = if (hinglish) {
                                "${"%.2f".format(m.totalLiters)} L · ${m.fillCount} baar petrol"
                            } else {
                                "${"%.2f".format(m.totalLiters)} L · ${m.fillCount} fill-up" + if (m.fillCount > 1) "s" else ""
                            },
                            amountText = formatInr(m.totalCostInr),
                            progress = fraction,
                            accent = FuelAmber
                        )
                    }
                }

                FuelHistorySection.YEARLY -> {
                    val grandTotal = yearlyList.sumOf { it.totalCostInr }
                    val grandLiters = yearlyList.sumOf { it.totalLiters }
                    val maxYearSpend = yearlyList.maxOfOrNull { it.totalCostInr }?.coerceAtLeast(1.0) ?: 1.0

                    item {
                        SpendHeroCard(
                            eyebrow = if (hinglish) "YEARLY TOTAL (${yearlyList.size} SAAL)" else "ALL YEARS (${yearlyList.size})",
                            totalText = formatInr(grandTotal),
                            detailText = if (hinglish) {
                                "${"%.1f".format(grandLiters)} L kul petrol · ${rawEntries.size} entries"
                            } else {
                                "${"%.1f".format(grandLiters)} L total fuel · ${rawEntries.size} entries"
                            },
                            accent = SafeEmerald
                        )
                    }

                    items(yearlyList, key = { it.year }) { y ->
                        val fraction = (y.totalCostInr / maxYearSpend).toFloat().coerceIn(0.04f, 1f)
                        val avgMonth = if (y.activeMonths > 0) y.totalCostInr / y.activeMonths else 0.0
                        SpendBreakdownCard(
                            title = "${y.year}",
                            subtitle = if (hinglish) {
                                "${"%.1f".format(y.totalLiters)} L · ${y.fillCount} entries · ${y.activeMonths} mahine (Avg ${formatInr(avgMonth)}/mo)"
                            } else {
                                "${"%.1f".format(y.totalLiters)} L · ${y.fillCount} fill-ups · ${y.activeMonths} mo (Avg ${formatInr(avgMonth)}/mo)"
                            },
                            amountText = formatInr(y.totalCostInr),
                            progress = fraction,
                            accent = SafeEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) FuelAmber else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) AsphaltBg else TextSecondary
        )
    }
}

@Composable
private fun SpendHeroCard(
    eyebrow: String,
    totalText: String,
    detailText: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(23.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = eyebrow, style = MaterialTheme.typography.labelSmall, color = accent)
            Text(
                text = totalText,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Text(text = detailText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun SpendBreakdownCard(
    title: String,
    subtitle: String,
    amountText: String,
    progress: Float,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AsphaltCard)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(AsphaltCardHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
        }
    }
}
