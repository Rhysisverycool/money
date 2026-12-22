package com.snapledger.ai.scanner

import com.snapledger.ai.data.local.ExpenseCategory
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.abs

data class ParsedReceipt(
    val merchant: String,
    val amount: Double,
    val taxAmount: Double,
    val category: ExpenseCategory,
    val timestampMillis: Long,
    val isTaxDeductible: Boolean,
    val deductionRate: Double,
    val paymentMethod: String,
    val notes: String,
    val confidenceScore: Float,
    val rawText: String
)

/**
 * High-accuracy heuristic receipt parser that transforms raw ML Kit OCR text into
 * structured, tax-deductible ledger entries.
 *
 * Ready for optional cloud upgrade: route [rawText] to your Gemini backend endpoint
 * when BuildConfig.AI_API_ENDPOINT is configured for Pro subscribers.
 */
object ReceiptParser {

    private val amountPattern = Pattern.compile("""(?i)(?:[$€£]|USD|EUR|GBP|CAD|AUD)?\s*(\d{1,3}(?:,\d{3})*(?:\.\d{2})|\d+\.\d{2})""")
    private val datePatterns = listOf(
        SimpleDateFormat("MM/dd/yyyy", Locale.US),
        SimpleDateFormat("MM-dd-yyyy", Locale.US),
        SimpleDateFormat("yyyy-MM-dd", Locale.US),
        SimpleDateFormat("dd/MM/yyyy", Locale.US),
        SimpleDateFormat("MMM dd, yyyy", Locale.US),
        SimpleDateFormat("MMM d, yyyy", Locale.US)
    )

    fun parse(rawText: String, fallbackMerchant: String = "Scanned Receipt"): ParsedReceipt {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val merchant = extractMerchant(lines, fallbackMerchant)
        val total = extractTotal(lines)
        val tax = extractTax(lines, total)
        val category = inferCategory(rawText, merchant)
        val timestamp = extractDate(rawText) ?: System.currentTimeMillis()
        val paymentMethod = extractPaymentMethod(rawText)
        val confidence = computeConfidence(merchant != fallbackMerchant, total > 0.0, tax > 0.0)

        return ParsedReceipt(
            merchant = merchant,
            amount = if (total > 0.0) total else 0.0,
            taxAmount = tax,
            category = category,
            timestampMillis = timestamp,
            isTaxDeductible = category.defaultDeductible,
            deductionRate = category.defaultDeductionRate,
            paymentMethod = paymentMethod,
            notes = if (category.defaultDeductible) {
                "Auto-classified as ${category.displayName} (${(category.defaultDeductionRate * 100).toInt()}% deductible)"
            } else {
                "Review deductibility before tax filing"
            },
            confidenceScore = confidence,
            rawText = rawText
        )
    }

    private fun extractMerchant(lines: List<String>, fallback: String): String {
        val skipWords = listOf("receipt", "invoice", "tax invoice", "order #", "welcome", "thank you", "copy")
        return lines.take(6)
            .firstOrNull { line ->
                val lower = line.lowercase(Locale.US)
                line.length in 3..42 &&
                    !lower.startsWith("http") &&
                    skipWords.none { lower == it || lower.startsWith("tel") || lower.startsWith("date") } &&
                    line.count { it.isLetter() } >= 3
            }
            ?.replace(Regex("""\s{2,}"""), " ")
            ?: fallback
    }

    private fun extractTotal(lines: List<String>): Double {
        val totalKeywords = listOf("grand total", "amount due", "balance due", "total due", "total", "charged")
        val candidates = mutableListOf<Double>()

        for (line in lines.reversed()) {
            val lower = line.lowercase(Locale.US)
            if (lower.contains("subtotal") || lower.contains("sub-total") || lower.contains("savings")) continue
            if (totalKeywords.any { lower.contains(it) }) {
                val found = findAmounts(line)
                if (found.isNotEmpty()) {
                    return found.maxOrNull() ?: 0.0
                }
            }
        }

        lines.forEach { candidates += findAmounts(it) }
        return candidates.maxOrNull() ?: 0.0
    }

    private fun extractTax(lines: List<String>, total: Double): Double {
        val taxKeywords = listOf("sales tax", "vat", "gst", "hst", "tax")
        for (line in lines) {
            val lower = line.lowercase(Locale.US)
            if (taxKeywords.any { lower.contains(it) } && !lower.contains("tax invoice") && !lower.contains("before tax")) {
                val value = findAmounts(line).lastOrNull()
                if (value != null && (total <= 0.0 || value < total * 0.35)) {
                    return value
                }
            }
        }
        return if (total > 0.0) kotlin.math.round((total * 0.0825) * 100.0) / 100.0 else 0.0
    }

    private fun extractDate(rawText: String): Long? {
        val dateRegex = Pattern.compile("""\b(\d{4}-\d{2}-\d{2}|\d{1,2}[/-]\d{1,2}[/-]\d{4}|[A-Za-z]{3}\s+\d{1,2},\s*\d{4})\b""")
        val matcher = dateRegex.matcher(rawText)
        while (matcher.find()) {
            val token = matcher.group(1) ?: continue
            for (format in datePatterns) {
                format.isLenient = false
                try {
                    val parsed = format.parse(token)
                    if (parsed != null && abs(System.currentTimeMillis() - parsed.time) < 1000L * 60 * 60 * 24 * 730) {
                        return parsed.time
                    }
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    private fun extractPaymentMethod(rawText: String): String {
        val lower = rawText.lowercase(Locale.US)
        val last4Match = Regex("""(?:x{2,}|\*{2,}|•{2,}|\bending in\s*)(\d{4})""").find(lower)
        val last4 = last4Match?.groupValues?.getOrNull(1)
        val brand = when {
            lower.contains("amex") || lower.contains("american express") -> "Amex"
            lower.contains("mastercard") || lower.contains("mc ") -> "Mastercard"
            lower.contains("visa") -> "Visa"
            lower.contains("apple pay") -> "Apple Pay"
            lower.contains("google pay") -> "Google Pay"
            lower.contains("cash") -> "Cash"
            else -> "Business Card"
        }
        return if (last4 != null) "$brand ••$last4" else brand
    }

    private fun inferCategory(rawText: String, merchant: String): ExpenseCategory {
        val text = "$merchant $rawText".lowercase(Locale.US)
        return when {
            listOf("aws", "amazon web", "google cloud", "openai", "adobe", "figma", "notion", "slack", "github", "stripe", "saas", "software", "subscription").any { text.contains(it) } ->
                ExpenseCategory.SOFTWARE
            listOf("delta", "united", "american air", "airline", "uber", "lyft", "hotel", "marriott", "hilton", "airbnb", "flight", "airport").any { text.contains(it) } ->
                ExpenseCategory.TRAVEL
            listOf("shell", "chevron", "exxon", "bp ", "fuel", "gasoline", "gallon", "pump", "petrol", "parking").any { text.contains(it) } ->
                ExpenseCategory.FUEL
            listOf("coffee", "cafe", "starbucks", "blue bottle", "restaurant", "bistro", "grill", "dinner", "lunch", "tip ", "doordash", "ubereats").any { text.contains(it) } ->
                ExpenseCategory.MEALS
            listOf("apple store", "best buy", "b&h", "laptop", "macbook", "monitor", "keyboard", "camera", "charger", "hardware").any { text.contains(it) } ->
                ExpenseCategory.EQUIPMENT
            listOf("meta ads", "google ads", "facebook ads", "linkedin", "mailchimp", "advertising", "marketing", "campaign").any { text.contains(it) } ->
                ExpenseCategory.MARKETING
            listOf("verizon", "t-mobile", "at&t", "comcast", "xfinity", "internet", "wireless", "mobile plan").any { text.contains(it) } ->
                ExpenseCategory.UTILITIES
            listOf("staples", "office depot", "wework", "paper", "toner", "supplies", "fedex", "ups").any { text.contains(it) } ->
                ExpenseCategory.OFFICE
            else -> ExpenseCategory.OFFICE
        }
    }

    private fun findAmounts(text: String): List<Double> {
        val matcher = amountPattern.matcher(text)
        val out = mutableListOf<Double>()
        while (matcher.find()) {
            val cleaned = matcher.group(1)?.replace(",", "") ?: continue
            val value = cleaned.toDoubleOrNull()
            if (value != null && value in 0.01..999999.99) {
                out.add(value)
            }
        }
        return out
    }

    private fun computeConfidence(hasMerchant: Boolean, hasTotal: Boolean, hasTax: Boolean): Float {
        var score = 0.55f
        if (hasMerchant) score += 0.18f
        if (hasTotal) score += 0.20f
        if (hasTax) score += 0.06f
        return score.coerceAtMost(0.99f)
    }

    fun generateSampleReceiptsRawText(): List<String> = listOf(
        """
        OPENAI, LLC
        API Platform Usage Invoice
        Date: 2026-12-18
        Token Compute Tier 4      142.00
        Priority Processing        25.00
        Sales Tax                  13.36
        TOTAL DUE                $180.36
        VISA •••• 4291
        Thank you for building!
        """.trimIndent(),
        """
        MARRIOTT DOWNTOWN
        Guest Folio Receipt
        12/15/2026
        Executive Room (2 Nights) 398.00
        High-Speed Wi-Fi           19.00
        Occupancy Tax              45.87
        AMOUNT DUE               $462.87
        AMEX ending in 1008
        """.trimIndent(),
        """
        SWEETGREEN BISTRO
        Client Working Lunch
        Date: Dec 19, 2026
        Harvest Bowls (x3)         51.75
        Beverages                  13.50
        Tax                         5.87
        Grand Total               $71.12
        Apple Pay ••4291
        """.trimIndent(),
        """
        B&H PHOTO VIDEO
        Order Receipt
        12/11/2026
        Rode Wireless Mic Pro     299.00
        Shipping                    0.00
        Sales Tax                  26.54
        TOTAL                    $325.54
        Mastercard **8842
        """.trimIndent()
    )
}
