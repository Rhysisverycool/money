package com.snapledger.ai

import com.snapledger.ai.data.local.ExpenseCategory
import com.snapledger.ai.scanner.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserTest {

    @Test
    fun parsesOpenAiInvoiceCorrectly() {
        val raw = """
            OPENAI, LLC
            API Platform Usage Invoice
            Date: 2026-12-18
            Token Compute Tier 4      142.00
            Sales Tax                  13.36
            TOTAL DUE                $155.36
            VISA •••• 4291
        """.trimIndent()

        val parsed = ReceiptParser.parse(raw)
        assertEquals("OPENAI, LLC", parsed.merchant)
        assertEquals(155.36, parsed.amount, 0.01)
        assertEquals(13.36, parsed.taxAmount, 0.01)
        assertEquals(ExpenseCategory.SOFTWARE, parsed.category)
        assertTrue(parsed.isTaxDeductible)
        assertEquals("Visa ••4291", parsed.paymentMethod)
    }

    @Test
    fun parsesClientMealAsFiftyPercentDeductible() {
        val raw = """
            BLUE BOTTLE COFFEE
            Client Lunch Meeting
            Tax 2.50
            Grand Total $42.50
            Apple Pay
        """.trimIndent()

        val parsed = ReceiptParser.parse(raw)
        assertEquals(ExpenseCategory.MEALS, parsed.category)
        assertEquals(0.5, parsed.deductionRate, 0.01)
        assertEquals(42.50, parsed.amount, 0.01)
    }
}
