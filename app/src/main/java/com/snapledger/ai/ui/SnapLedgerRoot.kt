package com.snapledger.ai.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.snapledger.ai.data.local.ReceiptEntity
import com.snapledger.ai.ui.components.ReceiptEditorSheet
import com.snapledger.ai.ui.screens.AnalyticsScreen
import com.snapledger.ai.ui.screens.DashboardScreen
import com.snapledger.ai.ui.screens.OnboardingScreen
import com.snapledger.ai.ui.screens.PaywallScreen
import com.snapledger.ai.ui.screens.ReceiptsScreen
import com.snapledger.ai.ui.screens.ScannerScreen
import com.snapledger.ai.ui.screens.SettingsScreen
import com.snapledger.ai.ui.state.AppDestination
import com.snapledger.ai.ui.state.MainUiState
import com.snapledger.ai.ui.state.MainViewModel

private fun destinationIcon(destination: AppDestination): ImageVector = when (destination) {
    AppDestination.DASHBOARD -> Icons.Rounded.Home
    AppDestination.RECEIPTS -> Icons.Rounded.ReceiptLong
    AppDestination.SCAN -> Icons.Rounded.DocumentScanner
    AppDestination.ANALYTICS -> Icons.Rounded.Insights
    AppDestination.SETTINGS -> Icons.Rounded.Settings
}

@Composable
fun SnapLedgerRoot(
    viewModel: MainViewModel,
    uiState: MainUiState,
    widthSizeClass: WindowWidthSizeClass,
    activity: Activity
) {
    val isWideScreen = widthSizeClass != WindowWidthSizeClass.Compact
    val snackbarHostState = remember { SnackbarHostState() }

    var showManualAddSheet by remember { mutableStateOf(false) }
    var editingReceipt by remember { mutableStateOf<ReceiptEntity?>(null) }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (!uiState.isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    if (!uiState.prefs.hasCompletedOnboarding) {
        OnboardingScreen { role, currency, taxRate ->
            viewModel.completeOnboarding(role, currency, taxRate)
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = uiState.activeDestination == dest,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = { Icon(destinationIcon(dest), contentDescription = dest.label) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!isWideScreen && uiState.activeDestination != AppDestination.SCAN) {
                    FloatingActionButton(
                        onClick = { viewModel.navigateTo(AppDestination.SCAN) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = "Scan Receipt")
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    // Persistent Tablet & Foldable NavigationRail
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                        header = {
                            Spacer(modifier = Modifier.size(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "SnapLedger AI",
                                    tint = Color(0xFF022C22)
                                )
                            }
                            Spacer(modifier = Modifier.size(16.dp))
                        }
                    ) {
                        AppDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = uiState.activeDestination == dest,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = { Icon(destinationIcon(dest), contentDescription = dest.label) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (uiState.activeDestination) {
                        AppDestination.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            isWideScreen = isWideScreen,
                            onScanClick = { viewModel.navigateTo(AppDestination.SCAN) },
                            onDemoScanClick = { viewModel.runDemoSampleScan() },
                            onExportClick = { viewModel.exportTaxCsv() },
                            onUpgradeClick = { viewModel.openPaywall() },
                            onReceiptClick = { receipt ->
                                viewModel.selectReceipt(receipt.id)
                                if (isWideScreen) {
                                    viewModel.navigateTo(AppDestination.RECEIPTS)
                                } else {
                                    editingReceipt = receipt
                                }
                            },
                            onSeeAllReceipts = { viewModel.navigateTo(AppDestination.RECEIPTS) }
                        )

                        AppDestination.RECEIPTS -> ReceiptsScreen(
                            uiState = uiState,
                            isWideScreen = isWideScreen,
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                            onSelectReceipt = { viewModel.selectReceipt(it.id) },
                            onAddManualClick = { showManualAddSheet = true },
                            onEditReceipt = { editingReceipt = it },
                            onDeleteReceipt = { viewModel.deleteReceipt(it) },
                            onExportClick = { viewModel.exportTaxCsv() }
                        )

                        AppDestination.SCAN -> ScannerScreen(
                            uiState = uiState,
                            onImageSelected = { viewModel.scanImageUri(it) },
                            onRunSampleScan = { viewModel.runDemoSampleScan() },
                            onUpgradeClick = { viewModel.openPaywall("Unlimited AI scans require SnapLedger Pro.") }
                        )

                        AppDestination.ANALYTICS -> AnalyticsScreen(
                            uiState = uiState,
                            onTaxRateChange = { viewModel.setTaxRate(it) },
                            onExportClick = { viewModel.exportTaxCsv() },
                            onUpgradeClick = { viewModel.openPaywall("Unlock CPA-ready CSV exports & full insights.") }
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onUpgradeClick = { viewModel.openPaywall() },
                            onRestoreClick = { viewModel.restorePurchases() },
                            onCurrencyChange = { viewModel.setCurrency(it) },
                            onTaxRateChange = { viewModel.setTaxRate(it) },
                            onBudgetChange = { viewModel.setMonthlyBudget(it) },
                            onDarkModeChange = { viewModel.setDarkMode(it) },
                            onResetDemoPro = { viewModel.resetSimulatedSubscription() },
                            onResetQuota = { viewModel.resetFreeScanQuota() }
                        )
                    }
                }
            }
        }

        // Full-screen (phone) or centered luxury modal (tablet) Paywall overlay
        if (uiState.showPaywall) {
            PaywallScreen(
                plans = uiState.billing.availablePlans,
                activePlanId = uiState.billing.activePlanId,
                triggerReason = uiState.paywallTriggerReason,
                isWideScreen = isWideScreen,
                onPurchase = { plan -> viewModel.purchasePlan(activity, plan) },
                onRestore = { viewModel.restorePurchases() },
                onDismiss = { viewModel.dismissPaywall() }
            )
        }
    }

    // Review AI Scan result sheet
    val parsed = uiState.lastParsedReceipt
    if (parsed != null) {
        ReceiptEditorSheet(
            currency = uiState.prefs.currency,
            initialParsed = parsed,
            onDismiss = { viewModel.clearParsedDraft() },
            onSave = { merchant, amount, tax, cat, ded, rate, payment, notes ->
                viewModel.saveNewReceipt(
                    merchant = merchant,
                    amount = amount,
                    taxAmount = tax,
                    category = cat,
                    isTaxDeductible = ded,
                    deductionRate = rate,
                    paymentMethod = payment,
                    notes = notes,
                    timestampMillis = parsed.timestampMillis,
                    imageUri = uiState.lastScannedImageUri,
                    rawOcrText = parsed.rawText,
                    confidenceScore = parsed.confidenceScore
                )
            }
        )
    }

    // Manual add sheet
    if (showManualAddSheet) {
        ReceiptEditorSheet(
            currency = uiState.prefs.currency,
            onDismiss = { showManualAddSheet = false },
            onSave = { merchant, amount, tax, cat, ded, rate, payment, notes ->
                viewModel.saveNewReceipt(merchant, amount, tax, cat, ded, rate, payment, notes)
                showManualAddSheet = false
            }
        )
    }

    // Edit existing receipt sheet
    val toEdit = editingReceipt
    if (toEdit != null) {
        ReceiptEditorSheet(
            currency = uiState.prefs.currency,
            existingReceipt = toEdit,
            onDismiss = { editingReceipt = null },
            onSave = { merchant, amount, tax, cat, ded, rate, payment, notes ->
                viewModel.updateReceipt(
                    toEdit.copy(
                        merchant = merchant.ifBlank { toEdit.merchant },
                        amount = amount,
                        taxAmount = tax,
                        category = cat.name,
                        isTaxDeductible = ded,
                        deductionRate = rate,
                        paymentMethod = payment,
                        notes = notes
                    )
                )
                editingReceipt = null
            },
            onDelete = {
                viewModel.deleteReceipt(toEdit)
                editingReceipt = null
            }
        )
    }
}
