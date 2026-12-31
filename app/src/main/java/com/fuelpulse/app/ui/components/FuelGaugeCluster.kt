package com.fuelpulse.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fuelpulse.app.model.FillUpWithMileage
import com.fuelpulse.app.model.RefuelStatus
import com.fuelpulse.app.ui.theme.LowCaution
import com.fuelpulse.app.ui.theme.ReserveRed
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun FuelGaugeCluster(
    tankPercent: Float,
    remainingKm: Double,
    fuelLeftLiters: Double,
    tankCapacityLiters: Double,
    status: RefuelStatus,
    modifier: Modifier = Modifier
) {
    val animatedPercent by animateFloatAsState(
        targetValue = tankPercent.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "gauge_pct"
    )

    val gaugeColor = when (status) {
        RefuelStatus.SAFE -> SafeEmerald
        RefuelStatus.LOW_SOON -> LowCaution
        RefuelStatus.REFUEL_TODAY -> ReserveRed
        RefuelStatus.NEEDS_DATA -> TextMuted
    }

    Box(
        modifier = modifier.size(226.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 20.dp.toPx()
            val inset = stroke / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val startAngle = 140f
            val sweepTotal = 260f

            // Background track
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Reserve zone indicator (bottom 20%)
            drawArc(
                color = ReserveRed.copy(alpha = 0.35f),
                startAngle = startAngle,
                sweepAngle = sweepTotal * 0.20f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke * 0.45f, cap = StrokeCap.Round)
            )

            // Active fuel fill arc
            if (animatedPercent > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ReserveRed, LowCaution, gaugeColor, gaugeColor)
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * animatedPercent,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (status == RefuelStatus.NEEDS_DATA) "--" else "${remainingKm.roundToInt()}",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimary
            )
            Text(
                text = "KM LEFT (EST.)",
                style = MaterialTheme.typography.labelSmall,
                color = gaugeColor
            )
            Text(
                text = "${"%.1f".format(fuelLeftLiters)} / ${"%.1f".format(tankCapacityLiters)} L",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun MileageTrendChart(
    items: List<FillUpWithMileage>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val points = items.reversed().mapNotNull { it.mileageKmpl }
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(110.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Add 2+ fill-ups to see your mileage trend chart",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
        return
    }

    val minVal = (points.minOrNull() ?: 0.0) - 4.0
    val maxVal = (points.maxOrNull() ?: 10.0) + 4.0
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val padX = 18.dp.toPx()
        val padY = 14.dp.toPx()
        val usableW = size.width - padX * 2
        val usableH = size.height - padY * 2

        val coords = points.mapIndexed { idx, v ->
            val x = padX + usableW * (idx.toFloat() / (points.size - 1).coerceAtLeast(1))
            val norm = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
            val y = padY + usableH * (1f - norm)
            Offset(x, y)
        }

        // Subtle horizontal baseline guides
        for (i in 0..2) {
            val gy = padY + usableH * (i / 2f)
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(padX, gy),
                end = Offset(size.width - padX, gy),
                strokeWidth = 1.dp.toPx()
            )
        }

        val path = Path().apply {
            coords.forEachIndexed { i, p ->
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        coords.forEach { p ->
            drawCircle(color = Color(0xFF0B0D12), radius = 6.dp.toPx(), center = p)
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = p)
        }
    }
}

@Composable
fun NextServiceProgressCard(
    summary: com.fuelpulse.app.model.ServiceSummary,
    onLogServiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (summary.status) {
        com.fuelpulse.app.model.ServiceDueStatus.OK -> SafeEmerald
        com.fuelpulse.app.model.ServiceDueStatus.DUE_SOON -> LowCaution
        com.fuelpulse.app.model.ServiceDueStatus.OVERDUE -> ReserveRed
    }
    val statusLabel = when (summary.status) {
        com.fuelpulse.app.model.ServiceDueStatus.OK -> "On Track"
        com.fuelpulse.app.model.ServiceDueStatus.DUE_SOON -> "Due Soon"
        com.fuelpulse.app.model.ServiceDueStatus.OVERDUE -> "Service Overdue!"
    }
    val animKm by animateFloatAsState(
        targetValue = summary.kmProgress,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "svc_km"
    )
    val animDays by animateFloatAsState(
        targetValue = summary.daysProgress,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "svc_days"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "NEXT SERVICE DUE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = "Every ${summary.intervalKm.roundToInt()} km or ${summary.intervalMonths} months",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelLarge,
                color = statusColor
            )
        }

        // Distance Progress
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Distance",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = if (summary.kmRemaining <= 0.0) {
                        "Over by ${(-summary.kmRemaining).roundToInt()} km"
                    } else {
                        "${summary.kmRemaining.roundToInt()} km left (at ${summary.nextDueOdometerKm.roundToInt()} km)"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor
                )
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { animKm },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = statusColor,
                trackColor = Color.White.copy(alpha = 0.08f),
                strokeCap = StrokeCap.Round
            )
        }

        // Days Progress
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Time",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = if (summary.daysRemaining <= 0) {
                        "Over by ${-summary.daysRemaining} days"
                    } else {
                        "${summary.daysRemaining} days left (${com.fuelpulse.app.model.FuelCalculator.formatShortDate(summary.nextDueDateMs)})"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor
                )
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { animDays },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = statusColor.copy(alpha = 0.85f),
                trackColor = Color.White.copy(alpha = 0.08f),
                strokeCap = StrokeCap.Round
            )
        }

        androidx.compose.material3.TextButton(
            onClick = onLogServiceClick,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Log Service & Reset Countdown →", color = com.fuelpulse.app.ui.theme.FuelAmber)
        }
    }
}
