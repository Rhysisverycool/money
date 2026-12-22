package com.snapledger.ai.scanner

import com.snapledger.ai.BuildConfig
import com.snapledger.ai.data.local.ExpenseCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls your serverless Cloudflare Worker proxy (proxy/src/index.js) for Pro Cloud AI
 * receipt parsing while keeping your GEMINI_API_KEY strictly off-device.
 *
 * Uses stdlib HttpURLConnection + org.json so it adds zero APK bloat or extra libraries.
 */
object GeminiProxyClient {

    val isConfigured: Boolean
        get() = BuildConfig.AI_API_ENDPOINT.isNotBlank()

    suspend fun extract(rawText: String, currency: String): Result<ParsedReceipt> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(isConfigured) { "AI_API_ENDPOINT is not configured" }
                val url = URL(BuildConfig.AI_API_ENDPOINT.trim())
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    if (BuildConfig.AI_APP_TOKEN.isNotBlank()) {
                        setRequestProperty("X-App-Token", BuildConfig.AI_APP_TOKEN)
                    }
                }

                try {
                    val body = JSONObject().apply {
                        put("rawText", rawText)
                        put("currency", currency)
                    }.toString()

                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(body)
                        writer.flush()
                    }

                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()

                    if (code !in 200..299) {
                        error("Proxy HTTP $code: ${responseText.take(200)}")
                    }

                    val json = JSONObject(responseText)
                    val category = ExpenseCategory.fromName(json.optString("category", "OFFICE"))
                    val isDeductible = json.optBoolean("isTaxDeductible", category.defaultDeductible)
                    val rate = if (isDeductible) {
                        json.optDouble("deductionRate", category.defaultDeductionRate).coerceIn(0.0, 1.0)
                    } else {
                        0.0
                    }

                    ParsedReceipt(
                        merchant = json.optString("merchant", "Scanned Receipt").ifBlank { "Scanned Receipt" },
                        amount = json.optDouble("amount", 0.0).coerceAtLeast(0.0),
                        taxAmount = json.optDouble("taxAmount", 0.0).coerceAtLeast(0.0),
                        category = category,
                        timestampMillis = System.currentTimeMillis(),
                        isTaxDeductible = isDeductible,
                        deductionRate = rate,
                        paymentMethod = json.optString("paymentMethod", "Business Card").ifBlank { "Business Card" },
                        notes = json.optString("notes", "").ifBlank {
                            "Extracted via Cloud AI (${json.optString("provider", "Gemini")})"
                        },
                        confidenceScore = json.optDouble("confidenceScore", 0.96).toFloat().coerceIn(0.5f, 0.99f),
                        rawText = rawText
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }
}
