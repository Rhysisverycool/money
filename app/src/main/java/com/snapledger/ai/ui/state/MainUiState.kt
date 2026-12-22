package com.snapledger.ai.ui.state

import com.snapledger.ai.billing.BillingState
import com.snapledger.ai.data.local.ExpenseCategory
import com.snapledger.ai.data.local.ReceiptEntity
import com.snapledger.ai.data.preferences.UserPrefsState
import com.snapledger.ai.scanner.ParsedReceipt
import java.util.Calendar

const val FREE_MONTHLY_SCAN_LIMIT = 5

enum class AppDestination(val label: String) {
    DASHBOARD("Home"),
    RECEIPTS("Receipts"),
    SCAN("Scan AI"),
    ANALYTICS("Insights"),
    SETTINGS("Settings")
}

data class CategoryBreakdown(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val count: Int,
    val share: Float
)

data class MonthlyBarData(
    val label: String,
    val total: Double,
    val deductible: Double
)

data class MainUiState(
    val isReady: Boolean = false,
    val prefs: UserPrefsState = UserPrefsState(),
    val billing: BillingState = BillingState(),
    val receipts: List<ReceiptEntity> = emptyList(),
    val selectedCategoryFilter: ExpenseCategory? = null,
    val searchQuery: String = "",
    val selectedReceiptId: Long? = null,
    val activeDestination: AppDestination = AppDestination.DASHBOARD,
    val showPaywall: Boolean = false,
    val paywallTriggerReason: String? = null,
    val isScanning: Boolean = false,
    val lastParsedReceipt: ParsedReceipt? = null,
    val lastScannedImageUri: String? = null,
    val toastMessage: String? = null
) {
    val isPro: Boolean get() = billing.isPro

    val scansRemainingFree: Int
        get() = (FREE_MONTHLY_SCAN_LIMIT - prefs.scansUsedThisMonth).coerceAtLeast(0)

    val canScanMore: Boolean
        get() = isPro || prefs.scansUsedThisMonth < FREE_MONTHLY_SCAN_LIMIT

    val filteredReceipts: List<ReceiptEntity>
        get() = receipts.filter { r ->
            val matchesCat = selectedCategoryFilter == null || r.categoryEnum == selectedCategoryFilter
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                r.merchant.contains(q, ignoreCase = true) ||
                r.notes.contains(q, ignoreCase = true) ||
                r.categoryEnum.displayName.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }

    val totalSpend: Double
        get() = receipts.sumOf { it.amount }

    val totalTaxDeductible: Double
        get() = receipts.sumOf { it.deductibleAmount }

    val estimatedTaxSavings: Double
        get() = totalTaxDeductible * (prefs.taxRatePercent / 100.0)

    val thisMonthSpend: Double
        get() {
            val now = Calendar.getInstance()
            val year = now.get(Calendar.YEAR)
            val month = now.get(Calendar.MONTH)
            return receipts.filter {
                val c = Calendar.getInstance().apply { timeInMillis = it.timestampMillis }
                c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
            }.sumOf { it.amount }
        }

    val categoryBreakdowns: List<CategoryBreakdown>
        get() {
            val grand = totalSpend
            if (grand <= 0.0) return emptyList()
            return receipts.groupBy { it.categoryEnum }
                .map { (cat, list) ->
                    val sum = list.sumOf { it.amount }
                    CategoryBreakdown(
                        category = cat,
                        totalAmount = sum,
                        count = list.size,
                        share = (sum / grand).toFloat().coerceIn(0f, 1f)
                    )
                }
                .sortedByDescending { it.totalAmount }
        }

    val monthlyBars: List<MonthlyBarData>
        get() {
            val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val now = Calendar.getInstance()
            val result = mutableListOf<MonthlyBarData>()
            for (offset in 5 downTo 0) {
                val target = (now.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
                val y = target.get(Calendar.YEAR)
                val m = target.get(Calendar.MONTH)
                val bucket = receipts.filter {
                    val c = Calendar.getInstance().apply { timeInMillis = it.timestampMillis }
                    c.get(Calendar.YEAR) == y && c.get(Calendar.MONTH) == m
                }
                result.add(
                    MonthlyBarData(
                        label = monthNames[m],
                        total = bucket.sumOf { it.amount },
                        deductible = bucket.sumOf { it.deductibleAmount }
                    )
                )
            }
            return result
        }

    val selectedReceipt: ReceiptEntity?
        get() = receipts.firstOrNull { it.id == selectedReceiptId } ?: filteredReceipts.firstOrNull()
}
