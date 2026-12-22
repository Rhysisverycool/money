package com.snapledger.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapledger.ai.ui.components.GlassCard
import com.snapledger.ai.ui.components.MonthlySpendChart
import com.snapledger.ai.ui.components.formatMoney
import com.snapledger.ai.ui.state.MainUiState

@Composable
fun AnalyticsScreen(
    uiState: MainUiState,
    onTaxRateChange: (Int) -> Unit,
    onExportClick: () -> Unit,
    onUpgradeClick: () -> Unit
) {
    val currency = uiState.prefs.currency
    val annualProjection = (uiState.estimatedTaxSavings / (uiState.receipts.size.coerceAtLeast(1) / 30.0).coerceAtLeast(1.0))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Tax & Spend Insights", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Optimize deductions before quarterly tax deadlines",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Write-Off Ratio", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        val pct = if (uiState.totalSpend > 0) ((uiState.totalTaxDeductible / uiState.totalSpend) * 100).toInt() else 0
                        Text("$pct%", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        Text("of tracked spend", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Est. Tax Refund", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            formatMoney(uiState.estimatedTaxSavings, currency),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text("at ${uiState.prefs.taxRatePercent}% tax rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            GlassCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive Tax Bracket Simulator", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${uiState.prefs.taxRatePercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = uiState.prefs.taxRatePercent.toFloat(),
                        onValueChange = { onTaxRateChange(it.toInt()) },
                        valueRange = 12f..45f
                    )
                    Text(
                        "Slide to match your federal + state effective tax rate. Current projected savings: ${formatMoney(annualProjection.coerceAtLeast(uiState.estimatedTaxSavings), currency)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            GlassCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Monthly Spend vs Deductible", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    MonthlySpendChart(bars = uiState.monthlyBars, currency = currency)
                }
            }
        }

        item {
            Text("Breakdown by Category", style = MaterialTheme.typography.titleLarge)
        }

        items(uiState.categoryBreakdowns, key = { it.category.name }) { item ->
            val catColor = Color(item.category.colorHex)
            GlassCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.category.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.count} receipt${if (item.count == 1) "" else "s"} · ${(item.share * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            formatMoney(item.totalAmount, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { item.share },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = catColor,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                }
            }
        }

        item {
            GlassCard(highlighted = !uiState.isPro) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (uiState.isPro) Icons.Rounded.Download else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            if (uiState.isPro) "CPA Tax Report Ready" else "Export CPA-Ready Tax Package (Pro)",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        "One-tap RFC-4180 CSV export with merchant, category, tax paid, deduction percentage, and estimated write-off savings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = if (uiState.isPro) onExportClick else onUpgradeClick,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isPro) Icons.Rounded.Download else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.isPro) "Export Tax CSV Now" else "Unlock Tax Exports with Pro")
                    }
                }
            }
        }
    }
}
