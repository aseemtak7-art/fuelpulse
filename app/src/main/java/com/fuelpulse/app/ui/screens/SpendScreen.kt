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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.model.FillUpWithMileage
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private fun formatSpendInr(amount: Double): String {
    val nf = NumberFormat.getIntegerInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
    return "₹${nf.format(amount.roundToInt())}"
}

@Composable
fun MonthlySpendScreen(
    vehicleName: String,
    items: List<FillUpWithMileage>,
    hinglish: Boolean,
    bottomPadding: PaddingValues
) {
    val rawEntries = remember(items) { items.map { it.entry } }
    val monthlyList = remember(rawEntries) { FuelCalculator.computeMonthlySpend(rawEntries) }
    val grandTotal = monthlyList.sumOf { it.totalCostInr }
    val grandLiters = monthlyList.sumOf { it.totalLiters }
    val maxMonthSpend = monthlyList.maxOfOrNull { it.totalCostInr }?.coerceAtLeast(1.0) ?: 1.0
    val avgPerMonth = if (monthlyList.isNotEmpty()) grandTotal / monthlyList.size else 0.0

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
            Column {
                Text(text = vehicleName.uppercase(), style = MaterialTheme.typography.labelSmall, color = FuelAmber)
                Text(
                    text = if (hinglish) "Monthly Petrol" else "Monthly Spend",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
            }
        }

        if (monthlyList.isEmpty()) {
            item {
                EmptySpendState(
                    text = if (hinglish) {
                        "Abhi koi petrol entry nahi hai. Add Fuel se entry daalte hi har mahine ka total yahan dikhega!"
                    } else {
                        "No petrol logs yet. Add a fill-up to see month-by-month totals here!"
                    }
                )
            }
        } else {
            item {
                SpendHeroSummaryCard(
                    icon = Icons.Rounded.CalendarMonth,
                    eyebrow = if (hinglish) "MONTHLY TOTAL (${monthlyList.size} MAHINE)" else "ALL MONTHS (${monthlyList.size})",
                    totalText = formatSpendInr(grandTotal),
                    detailText = if (hinglish) {
                        "${"%.1f".format(grandLiters)} L total · Avg ${formatSpendInr(avgPerMonth)}/mahina"
                    } else {
                        "${"%.1f".format(grandLiters)} L total · Avg ${formatSpendInr(avgPerMonth)}/month"
                    },
                    accent = FuelAmber
                )
            }

            items(monthlyList, key = { "${it.year}_${it.monthZeroBased}" }) { m ->
                val fraction = (m.totalCostInr / maxMonthSpend).toFloat().coerceIn(0.04f, 1f)
                SpendRowCard(
                    title = m.label,
                    subtitle = if (hinglish) {
                        "${"%.2f".format(m.totalLiters)} L · ${m.fillCount} baar petrol"
                    } else {
                        "${"%.2f".format(m.totalLiters)} L · ${m.fillCount} fill-up" + if (m.fillCount > 1) "s" else ""
                    },
                    amountText = formatSpendInr(m.totalCostInr),
                    progress = fraction,
                    accent = FuelAmber
                )
            }
        }
    }
}

@Composable
fun YearlySpendScreen(
    vehicleName: String,
    items: List<FillUpWithMileage>,
    hinglish: Boolean,
    bottomPadding: PaddingValues
) {
    val rawEntries = remember(items) { items.map { it.entry } }
    val yearlyList = remember(rawEntries) { FuelCalculator.computeYearlySpend(rawEntries) }
    val grandTotal = yearlyList.sumOf { it.totalCostInr }
    val grandLiters = yearlyList.sumOf { it.totalLiters }
    val maxYearSpend = yearlyList.maxOfOrNull { it.totalCostInr }?.coerceAtLeast(1.0) ?: 1.0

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
            Column {
                Text(text = vehicleName.uppercase(), style = MaterialTheme.typography.labelSmall, color = SafeEmerald)
                Text(
                    text = if (hinglish) "Yearly Petrol" else "Yearly Spend",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
            }
        }

        if (yearlyList.isEmpty()) {
            item {
                EmptySpendState(
                    text = if (hinglish) {
                        "Abhi koi petrol entry nahi hai. Add Fuel se entry daalte hi har saal ka total yahan dikhega!"
                    } else {
                        "No petrol logs yet. Add a fill-up to see year-by-year totals here!"
                    }
                )
            }
        } else {
            item {
                SpendHeroSummaryCard(
                    icon = Icons.Rounded.DateRange,
                    eyebrow = if (hinglish) "YEARLY TOTAL (${yearlyList.size} SAAL)" else "ALL YEARS (${yearlyList.size})",
                    totalText = formatSpendInr(grandTotal),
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
                SpendRowCard(
                    title = "${y.year}",
                    subtitle = if (hinglish) {
                        "${"%.1f".format(y.totalLiters)} L · ${y.fillCount} entries · ${y.activeMonths} mahine (Avg ${formatSpendInr(avgMonth)}/mo)"
                    } else {
                        "${"%.1f".format(y.totalLiters)} L · ${y.fillCount} fill-ups · ${y.activeMonths} mo (Avg ${formatSpendInr(avgMonth)}/mo)"
                    },
                    amountText = formatSpendInr(y.totalCostInr),
                    progress = fraction,
                    accent = SafeEmerald
                )
            }
        }
    }
}

@Composable
private fun EmptySpendState(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun SpendHeroSummaryCard(
    icon: ImageVector,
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
                imageVector = icon,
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
private fun SpendRowCard(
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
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
