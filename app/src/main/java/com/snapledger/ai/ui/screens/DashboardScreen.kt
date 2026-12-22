package com.snapledger.ai.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapledger.ai.data.local.ReceiptEntity
import com.snapledger.ai.ui.components.GlassCard
import com.snapledger.ai.ui.components.MonthlySpendChart
import com.snapledger.ai.ui.components.ProBadge
import com.snapledger.ai.ui.components.ProUpgradeBanner
import com.snapledger.ai.ui.components.ReceiptRowCard
import com.snapledger.ai.ui.components.formatMoney
import com.snapledger.ai.ui.state.MainUiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    isWideScreen: Boolean,
    onScanClick: () -> Unit,
    onDemoScanClick: () -> Unit,
    onExportClick: () -> Unit,
    onUpgradeClick: () -> Unit,
    onReceiptClick: (ReceiptEntity) -> Unit,
    onSeeAllReceipts: () -> Unit
) {
    val currency = uiState.prefs.currency
    val budgetProgress = (uiState.thisMonthSpend / uiState.prefs.monthlyBudget).toFloat().coerceIn(0f, 1f)

    if (isWideScreen) {
        // Tablet / Expanded Two-Pane Dashboard
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1.05f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    DashboardHeader(uiState = uiState, onUpgradeClick = onUpgradeClick)
                }
                item {
                    HeroSavingsCard(uiState = uiState, currency = currency)
                }
                item {
                    QuickActionsRow(
                        onScanClick = onScanClick,
                        onDemoScanClick = onDemoScanClick,
                        onExportClick = onExportClick
                    )
                }
                if (!uiState.isPro) {
                    item {
                        ProUpgradeBanner(
                            scansRemaining = uiState.scansRemainingFree,
                            onUpgradeClick = onUpgradeClick
                        )
                    }
                }
                item {
                    BudgetCard(
                        thisMonthSpend = uiState.thisMonthSpend,
                        monthlyBudget = uiState.prefs.monthlyBudget,
                        progress = budgetProgress,
                        currency = currency
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    GlassCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("6-Month Write-Off Trend", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            MonthlySpendChart(bars = uiState.monthlyBars, currency = currency)
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Receipts", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onSeeAllReceipts) { Text("View All") }
                    }
                }
                items(uiState.receipts.take(6), key = { it.id }) { receipt ->
                    ReceiptRowCard(
                        receipt = receipt,
                        currency = currency,
                        taxRatePercent = uiState.prefs.taxRatePercent,
                        onClick = { onReceiptClick(receipt) }
                    )
                }
            }
        }
    } else {
        // Phone Single-Pane Dashboard
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DashboardHeader(uiState = uiState, onUpgradeClick = onUpgradeClick)
            }
            item {
                HeroSavingsCard(uiState = uiState, currency = currency)
            }
            item {
                QuickActionsRow(
                    onScanClick = onScanClick,
                    onDemoScanClick = onDemoScanClick,
                    onExportClick = onExportClick
                )
            }
            if (!uiState.isPro) {
                item {
                    ProUpgradeBanner(
                        scansRemaining = uiState.scansRemainingFree,
                        onUpgradeClick = onUpgradeClick
                    )
                }
            }
            item {
                BudgetCard(
                    thisMonthSpend = uiState.thisMonthSpend,
                    monthlyBudget = uiState.prefs.monthlyBudget,
                    progress = budgetProgress,
                    currency = currency
                )
            }
            item {
                GlassCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("6-Month Write-Off Trend", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        MonthlySpendChart(bars = uiState.monthlyBars, currency = currency)
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Receipts", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onSeeAllReceipts) { Text("View All") }
                }
            }
            items(uiState.receipts.take(5), key = { it.id }) { receipt ->
                ReceiptRowCard(
                    receipt = receipt,
                    currency = currency,
                    taxRatePercent = uiState.prefs.taxRatePercent,
                    onClick = { onReceiptClick(receipt) }
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(uiState: MainUiState, onUpgradeClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "SnapLedger AI",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "${uiState.prefs.userRole} · ${uiState.receipts.size} tracked receipts",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (uiState.isPro) {
            ProBadge()
        } else {
            FilledTonalButton(onClick = onUpgradeClick) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Go Pro")
            }
        }
    }
}

@Composable
private fun HeroSavingsCard(uiState: MainUiState, currency: String) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF065F46), Color(0xFF0B3B2E), Color(0xFF0E1D33))
                )
            )
            .padding(22.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Savings,
                    contentDescription = null,
                    tint = Color(0xFF6EE7B7),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "ESTIMATED TAX SAVINGS (${uiState.prefs.taxRatePercent}% BRACKET)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA7F3D0)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatMoney(uiState.estimatedTaxSavings, currency),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Logged",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Text(
                        text = formatMoney(uiState.totalSpend, currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Deductible Base",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Text(
                        text = formatMoney(uiState.totalTaxDeductible, currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF6EE7B7)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onScanClick: () -> Unit,
    onDemoScanClick: () -> Unit,
    onExportClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onScanClick,
            modifier = Modifier
                .weight(1.25f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Scan AI")
        }
        FilledTonalButton(
            onClick = onDemoScanClick,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Sample")
        }
        FilledTonalButton(
            onClick = onExportClick,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("CSV")
        }
    }
}

@Composable
private fun BudgetCard(
    thisMonthSpend: Double,
    monthlyBudget: Double,
    progress: Float,
    currency: String
) {
    GlassCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("This Month's Expense Budget", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (progress > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (progress > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
            Text(
                text = "${formatMoney(thisMonthSpend, currency)} of ${formatMoney(monthlyBudget, currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
