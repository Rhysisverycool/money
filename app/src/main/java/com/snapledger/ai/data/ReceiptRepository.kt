package com.snapledger.ai.data

import com.snapledger.ai.data.local.ExpenseCategory
import com.snapledger.ai.data.local.ReceiptDao
import com.snapledger.ai.data.local.ReceiptEntity
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class ReceiptRepository(private val dao: ReceiptDao) {

    val receipts: Flow<List<ReceiptEntity>> = dao.observeAll()

    suspend fun addReceipt(receipt: ReceiptEntity): Long = dao.insert(receipt)

    suspend fun updateReceipt(receipt: ReceiptEntity) = dao.update(receipt)

    suspend fun deleteReceipt(receipt: ReceiptEntity) = dao.delete(receipt)

    suspend fun seedInitialReceiptsIfEmpty(currency: String) {
        if (dao.count() > 0) return
        val now = System.currentTimeMillis()
        val day = TimeUnit.DAYS.toMillis(1)
        val samples = listOf(
            ReceiptEntity(
                merchant = "Google Cloud Platform",
                amount = 184.50,
                taxAmount = 14.76,
                currency = currency,
                category = ExpenseCategory.SOFTWARE.name,
                timestampMillis = now - 1 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Corporate Visa ••4291",
                notes = "Production hosting & AI API compute",
                confidenceScore = 0.99f
            ),
            ReceiptEntity(
                merchant = "Delta Air Lines",
                amount = 428.00,
                taxAmount = 38.52,
                currency = currency,
                category = ExpenseCategory.TRAVEL.name,
                timestampMillis = now - 3 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Amex Business ••1008",
                notes = "Round-trip client pitch flight (NYC -> ATX)",
                confidenceScore = 0.97f
            ),
            ReceiptEntity(
                merchant = "Blue Bottle Coffee",
                amount = 64.20,
                taxAmount = 5.45,
                currency = currency,
                category = ExpenseCategory.MEALS.name,
                timestampMillis = now - 4 * day,
                isTaxDeductible = true,
                deductionRate = 0.5,
                paymentMethod = "Apple Pay ••4291",
                notes = "Q4 strategy meeting with design partner",
                confidenceScore = 0.94f
            ),
            ReceiptEntity(
                merchant = "Apple Store",
                amount = 299.00,
                taxAmount = 26.91,
                currency = currency,
                category = ExpenseCategory.EQUIPMENT.name,
                timestampMillis = now - 8 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Corporate Visa ••4291",
                notes = "USB-C studio hub & travel charger",
                confidenceScore = 0.98f
            ),
            ReceiptEntity(
                merchant = "Meta Ads Manager",
                amount = 350.00,
                taxAmount = 0.0,
                currency = currency,
                category = ExpenseCategory.MARKETING.name,
                timestampMillis = now - 12 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Amex Business ••1008",
                notes = "Lead-gen campaign retargeting test",
                confidenceScore = 0.99f
            ),
            ReceiptEntity(
                merchant = "Shell Station",
                amount = 71.80,
                taxAmount = 4.30,
                currency = currency,
                category = ExpenseCategory.FUEL.name,
                timestampMillis = now - 18 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Corporate Visa ••4291",
                notes = "On-site client shoot travel fuel",
                confidenceScore = 0.93f
            ),
            ReceiptEntity(
                merchant = "Figma Organization",
                amount = 75.00,
                taxAmount = 6.00,
                currency = currency,
                category = ExpenseCategory.SOFTWARE.name,
                timestampMillis = now - 25 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Corporate Visa ••4291",
                notes = "Monthly design system seats",
                confidenceScore = 0.99f
            ),
            ReceiptEntity(
                merchant = "WeWork Day Pass",
                amount = 45.00,
                taxAmount = 3.60,
                currency = currency,
                category = ExpenseCategory.OFFICE.name,
                timestampMillis = now - 34 * day,
                isTaxDeductible = true,
                deductionRate = 1.0,
                paymentMethod = "Apple Pay ••4291",
                notes = "Downtown conference room booking",
                confidenceScore = 0.95f
            )
        )
        dao.insertAll(samples)
    }
}
