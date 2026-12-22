package com.snapledger.ai.ui.state

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapledger.ai.SnapLedgerApp
import com.snapledger.ai.billing.BillingManager
import com.snapledger.ai.billing.PaywallPlan
import com.snapledger.ai.data.ReceiptRepository
import com.snapledger.ai.data.local.ExpenseCategory
import com.snapledger.ai.data.local.ReceiptEntity
import com.snapledger.ai.data.preferences.UserPreferences
import com.snapledger.ai.export.CsvExporter
import com.snapledger.ai.scanner.GeminiProxyClient
import com.snapledger.ai.scanner.OcrEngine
import com.snapledger.ai.scanner.ParsedReceipt
import com.snapledger.ai.scanner.ReceiptParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val app: SnapLedgerApp,
    private val repository: ReceiptRepository,
    private val preferences: UserPreferences,
    private val ocrEngine: OcrEngine,
    private val billingManager: BillingManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var sampleIndex = 0

    init {
        viewModelScope.launch {
            combine(
                preferences.prefsFlow,
                repository.receipts,
                billingManager.billingState
            ) { prefs, receipts, billing ->
                Triple(prefs, receipts, billing)
            }.collect { (prefs, receipts, billing) ->
                if (!prefs.hasSeededSampleData) {
                    repository.seedInitialReceiptsIfEmpty(prefs.currency)
                    preferences.markSeeded()
                }
                if (prefs.simulatedProPlanId != null && !billing.isPro) {
                    billingManager.applySimulatedProPlan(prefs.simulatedProPlanId)
                }
                _uiState.update { current ->
                    current.copy(
                        isReady = true,
                        prefs = prefs,
                        receipts = receipts,
                        billing = billing,
                        toastMessage = billing.statusMessage ?: current.toastMessage
                    )
                }
                if (billing.statusMessage != null) {
                    billingManager.clearStatusMessage()
                }
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(activeDestination = destination) }
    }

    fun completeOnboarding(role: String, currency: String, taxRatePercent: Int) {
        viewModelScope.launch {
            preferences.completeOnboarding(role, currency, taxRatePercent)
            // Soft conversion touchpoint right after value personalization
            _uiState.update {
                it.copy(
                    showPaywall = true,
                    paywallTriggerReason = "Start your 3-day free trial to unlock unlimited AI tax write-offs."
                )
            }
        }
    }

    fun openPaywall(reason: String? = null) {
        _uiState.update {
            it.copy(showPaywall = true, paywallTriggerReason = reason)
        }
    }

    fun dismissPaywall() {
        _uiState.update { it.copy(showPaywall = false, paywallTriggerReason = null) }
    }

    fun purchasePlan(activity: Activity, plan: PaywallPlan) {
        billingManager.launchPurchase(activity, plan)
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
    }

    fun resetSimulatedSubscription() {
        billingManager.cancelSimulatedPro()
    }

    fun resetFreeScanQuota() {
        viewModelScope.launch {
            preferences.resetScanQuota()
            showToast("Free monthly scan quota reset to $FREE_MONTHLY_SCAN_LIMIT scans.")
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setCategoryFilter(category: ExpenseCategory?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun selectReceipt(id: Long?) {
        _uiState.update { it.copy(selectedReceiptId = id) }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch { preferences.setCurrency(currency) }
    }

    fun setTaxRate(ratePercent: Int) {
        viewModelScope.launch { preferences.setTaxRate(ratePercent) }
    }

    fun setMonthlyBudget(budget: Double) {
        viewModelScope.launch { preferences.setMonthlyBudget(budget) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setDarkMode(enabled) }
    }

    fun scanImageUri(uri: Uri) {
        if (!_uiState.value.canScanMore) {
            openPaywall("You've used all $FREE_MONTHLY_SCAN_LIMIT free AI scans this month. Upgrade for unlimited scans!")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, lastScannedImageUri = uri.toString()) }
            val result = ocrEngine.extractText(uri)
            result.onSuccess { text ->
                val parsed = if (text.isNotBlank()) {
                    // Pro users automatically get Cloud Gemini extraction when proxy is configured,
                    // with seamless fallback to zero-cost offline ML Kit + heuristic parsing.
                    val state = _uiState.value
                    if (state.isPro && GeminiProxyClient.isConfigured) {
                        GeminiProxyClient.extract(text, state.prefs.currency)
                            .getOrElse { ReceiptParser.parse(text) }
                    } else {
                        ReceiptParser.parse(text)
                    }
                } else {
                    ParsedReceipt(
                        merchant = "Scanned Receipt",
                        amount = 0.0,
                        taxAmount = 0.0,
                        category = ExpenseCategory.OFFICE,
                        timestampMillis = System.currentTimeMillis(),
                        isTaxDeductible = true,
                        deductionRate = 1.0,
                        paymentMethod = "Business Card",
                        notes = "Could not detect text clearly — enter details below.",
                        confidenceScore = 0.45f,
                        rawText = ""
                    )
                }
                preferences.incrementScanCount()
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        lastParsedReceipt = parsed
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        toastMessage = "OCR failed: ${err.localizedMessage ?: "Try a clearer photo"}"
                    )
                }
            }
        }
    }

    fun runDemoSampleScan() {
        if (!_uiState.value.canScanMore) {
            openPaywall("You've used all $FREE_MONTHLY_SCAN_LIMIT free AI scans this month. Upgrade for unlimited scans!")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, lastScannedImageUri = null) }
            delay(850) // Crisp scanning reveal
            val samples = ReceiptParser.generateSampleReceiptsRawText()
            val raw = samples[sampleIndex % samples.size]
            sampleIndex++
            val parsed = ReceiptParser.parse(raw)
            preferences.incrementScanCount()
            _uiState.update {
                it.copy(
                    isScanning = false,
                    lastParsedReceipt = parsed
                )
            }
        }
    }

    fun clearParsedDraft() {
        _uiState.update { it.copy(lastParsedReceipt = null, lastScannedImageUri = null) }
    }

    fun saveNewReceipt(
        merchant: String,
        amount: Double,
        taxAmount: Double,
        category: ExpenseCategory,
        isTaxDeductible: Boolean,
        deductionRate: Double,
        paymentMethod: String,
        notes: String,
        timestampMillis: Long = System.currentTimeMillis(),
        imageUri: String? = null,
        rawOcrText: String? = null,
        confidenceScore: Float = 0.95f
    ) {
        viewModelScope.launch {
            val id = repository.addReceipt(
                ReceiptEntity(
                    merchant = merchant.ifBlank { "Untitled Expense" },
                    amount = amount.coerceAtLeast(0.0),
                    taxAmount = taxAmount.coerceAtLeast(0.0),
                    currency = _uiState.value.prefs.currency,
                    category = category.name,
                    timestampMillis = timestampMillis,
                    isTaxDeductible = isTaxDeductible,
                    deductionRate = deductionRate.coerceIn(0.0, 1.0),
                    paymentMethod = paymentMethod.ifBlank { "Business Card" },
                    notes = notes,
                    imageUri = imageUri,
                    rawOcrText = rawOcrText,
                    confidenceScore = confidenceScore
                )
            )
            _uiState.update {
                it.copy(
                    lastParsedReceipt = null,
                    lastScannedImageUri = null,
                    selectedReceiptId = id,
                    toastMessage = "Receipt saved to ledger!"
                )
            }
        }
    }

    fun updateReceipt(receipt: ReceiptEntity) {
        viewModelScope.launch {
            repository.updateReceipt(receipt)
            showToast("Receipt updated.")
        }
    }

    fun deleteReceipt(receipt: ReceiptEntity) {
        viewModelScope.launch {
            repository.deleteReceipt(receipt)
            _uiState.update {
                it.copy(
                    selectedReceiptId = if (it.selectedReceiptId == receipt.id) null else it.selectedReceiptId,
                    toastMessage = "Deleted ${receipt.merchant}"
                )
            }
        }
    }

    fun exportTaxCsv() {
        val state = _uiState.value
        if (!state.isPro) {
            openPaywall("Tax-ready CSV & CPA exports are a SnapLedger Pro feature.")
            return
        }
        val result = CsvExporter.exportAndShare(app, state.receipts, state.prefs.taxRatePercent)
        result.onSuccess {
            showToast("Tax report CSV generated and ready to share!")
        }.onFailure { err ->
            showToast("Export failed: ${err.localizedMessage}")
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}

class MainViewModelFactory(private val app: SnapLedgerApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(
            app = app,
            repository = app.repository,
            preferences = app.preferences,
            ocrEngine = app.ocrEngine,
            billingManager = app.billingManager
        ) as T
    }
}
