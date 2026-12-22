package com.snapledger.ai.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.snapledger.ai.ui.state.MonthlyBarData

@Composable
fun MonthlySpendChart(
    bars: List<MonthlyBarData>,
    currency: String,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(bars) { revealed = true }
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "chartReveal"
    )

    val maxTotal = (bars.maxOfOrNull { it.total } ?: 1.0).coerceAtLeast(100.0)
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val totalColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
    val deductibleColor = MaterialTheme.colorScheme.primary

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .padding(top = 8.dp)
        ) {
            if (bars.isEmpty()) return@Canvas
            val count = bars.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(42.dp.toPx())
            val chartHeight = size.height

            bars.forEachIndexed { index, item ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                // Background track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                // Total spend bar
                val totalFrac = (item.total / maxTotal).toFloat().coerceIn(0f, 1f) * progress
                val totalH = chartHeight * totalFrac
                if (totalH > 2f) {
                    drawRoundRect(
                        color = totalColor,
                        topLeft = Offset(x, chartHeight - totalH),
                        size = Size(barWidth, totalH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
                // Deductible overlay bar
                val dedFrac = (item.deductible / maxTotal).toFloat().coerceIn(0f, 1f) * progress
                val dedH = chartHeight * dedFrac
                if (dedH > 2f) {
                    drawRoundRect(
                        color = deductibleColor,
                        topLeft = Offset(x, chartHeight - dedH),
                        size = Size(barWidth, dedH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bars.forEach { bar ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = bar.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = deductibleColor, label = "Tax Deductible")
            ChartLegendDot(color = totalColor, label = "Total Spend")
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Peak: ${formatMoney(maxTotal, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = Modifier.size(8.dp)) {
            drawCircle(color = color, radius = 4.dp.toPx())
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
