package com.snapledger.ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ExpenseCategory(
    val displayName: String,
    val defaultDeductible: Boolean,
    val defaultDeductionRate: Double,
    val colorHex: Long
) {
    SOFTWARE("Software & SaaS", true, 1.0, 0xFF38BDF8),
    TRAVEL("Travel & Flights", true, 1.0, 0xFF818CF8),
    MEALS("Client Meals", true, 0.5, 0xFFF59E0B),
    EQUIPMENT("Hardware & Gear", true, 1.0, 0xFF10B981),
    OFFICE("Office Supplies", true, 1.0, 0xFF34D399),
    FUEL("Fuel & Mileage", true, 1.0, 0xFFFB7185),
    MARKETING("Ads & Marketing", true, 1.0, 0xFFA78BFA),
    UTILITIES("Phone & Internet", true, 0.75, 0xFF2DD4BF),
    PERSONAL("Personal (Non-Biz)", false, 0.0, 0xFF64748B);

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OFFICE
    }
}

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val merchant: String,
    val amount: Double,
    val taxAmount: Double,
    val currency: String,
    val category: String,
    val timestampMillis: Long,
    val isTaxDeductible: Boolean,
    val deductionRate: Double,
    val paymentMethod: String,
    val notes: String,
    val imageUri: String? = null,
    val rawOcrText: String? = null,
    val confidenceScore: Float = 0.92f
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromName(category)

    val deductibleAmount: Double
        get() = if (isTaxDeductible) amount * deductionRate else 0.0
}
