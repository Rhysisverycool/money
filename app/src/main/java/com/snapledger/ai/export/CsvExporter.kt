package com.snapledger.ai.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.snapledger.ai.data.local.ReceiptEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun exportAndShare(context: Context, receipts: List<ReceiptEntity>, taxRatePercent: Int): Result<File> =
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val file = File(exportDir, "SnapLedger_TaxReport_$timestamp.csv")

            val csv = buildString {
                appendLine("Date,Merchant,Category,Currency,Total,Tax,Deductible,DeductionRate,DeductibleAmount,EstTaxSavings,PaymentMethod,Notes")
                receipts.forEach { r ->
                    val savings = r.deductibleAmount * (taxRatePercent / 100.0)
                    appendLine(
                        listOf(
                            dateFormat.format(Date(r.timestampMillis)),
                            escape(r.merchant),
                            escape(r.categoryEnum.displayName),
                            r.currency,
                            "%.2f".format(Locale.US, r.amount),
                            "%.2f".format(Locale.US, r.taxAmount),
                            if (r.isTaxDeductible) "YES" else "NO",
                            "${(r.deductionRate * 100).toInt()}%",
                            "%.2f".format(Locale.US, r.deductibleAmount),
                            "%.2f".format(Locale.US, savings),
                            escape(r.paymentMethod),
                            escape(r.notes)
                        ).joinToString(",")
                    )
                }
            }

            file.writeText(csv)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "SnapLedger AI — Tax-Ready Expense Export")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is your SnapLedger AI tax-ready expense ledger (${receipts.size} receipts)."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Export Tax CSV")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            file
        }

    private fun escape(value: String): String {
        val cleaned = value.replace("\n", " ").replace("\r", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
