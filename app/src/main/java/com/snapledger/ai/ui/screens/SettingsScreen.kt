package com.snapledger.ai.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.snapledger.ai.BuildConfig
import com.snapledger.ai.ui.components.GlassCard
import com.snapledger.ai.ui.components.ProBadge
import com.snapledger.ai.ui.components.formatMoney
import com.snapledger.ai.ui.state.MainUiState

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onUpgradeClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onCurrencyChange: (String) -> Unit,
    onTaxRateChange: (Int) -> Unit,
    onBudgetChange: (Double) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onResetDemoPro: () -> Unit,
    onResetQuota: () -> Unit
) {
    val currencies = listOf("USD", "EUR", "GBP", "CAD", "AUD")
    val budgets = listOf(1500.0, 3500.0, 5000.0, 10000.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings & Billing", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Manage subscription, tax assumptions & display preferences",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Subscription card
        item {
            GlassCard(highlighted = true) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SnapLedger Plan", style = MaterialTheme.typography.titleLarge)
                        ProBadge(if (uiState.isPro) "PRO ACTIVE" else "FREE TIER")
                    }
                    Text(
                        text = if (uiState.isPro) {
                            "Active plan: ${uiState.billing.activePlanId ?: "Pro"} · Unlimited AI scans & CPA exports unlocked."
                        } else {
                            "${uiState.scansRemainingFree} free AI scans left this month. Upgrade to remove limits & unlock tax exports."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onUpgradeClick,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (uiState.isPro) "View Plans" else "Upgrade to Pro")
                        }
                        OutlinedButton(
                            onClick = onRestoreClick,
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Restore")
                        }
                    }
                }
            }
        }

        // Tax & Currency settings
        item {
            GlassCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Currency", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currencies.forEach { code ->
                            FilterChip(
                                selected = uiState.prefs.currency == code,
                                onClick = { onCurrencyChange(code) },
                                label = { Text(code) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Effective Tax Rate", style = MaterialTheme.typography.titleMedium)
                        Text("${uiState.prefs.taxRatePercent}%", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = uiState.prefs.taxRatePercent.toFloat(),
                        onValueChange = { onTaxRateChange(it.toInt()) },
                        valueRange = 12f..45f
                    )

                    Text("Monthly Expense Budget", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        budgets.forEach { amount ->
                            FilterChip(
                                selected = uiState.prefs.monthlyBudget == amount,
                                onClick = { onBudgetChange(amount) },
                                label = { Text(formatMoney(amount, uiState.prefs.currency)) }
                            )
                        }
                    }
                }
            }
        }

        // Appearance
        item {
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Dark Obsidian Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "High-contrast fintech palette",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = uiState.prefs.darkMode, onCheckedChange = onDarkModeChange)
                }
            }
        }

        // Debug monetization sandbox helper
        if (BuildConfig.ENABLE_BILLING_SIMULATOR) {
            item {
                GlassCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Developer Monetization Sandbox", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Enabled only in debug builds so you can test the paywall, scan quota & export gates without Play Console setup.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onResetQuota,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Reset Scans")
                            }
                            if (uiState.isPro) {
                                OutlinedButton(
                                    onClick = onResetDemoPro,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Switch to Free")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SnapLedger AI v${BuildConfig.VERSION_NAME} · On-device ML Kit OCR · Google Play Billing v7",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
