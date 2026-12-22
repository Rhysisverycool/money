package com.snapledger.ai

import android.app.Application
import com.snapledger.ai.billing.BillingManager
import com.snapledger.ai.data.ReceiptRepository
import com.snapledger.ai.data.local.SnapLedgerDatabase
import com.snapledger.ai.data.preferences.UserPreferences
import com.snapledger.ai.scanner.OcrEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SnapLedgerApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: SnapLedgerDatabase
        private set
    lateinit var repository: ReceiptRepository
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var ocrEngine: OcrEngine
        private set
    lateinit var billingManager: BillingManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = SnapLedgerDatabase.getInstance(this)
        repository = ReceiptRepository(database.receiptDao())
        preferences = UserPreferences(this)
        ocrEngine = OcrEngine(this)
        billingManager = BillingManager(this) { planId ->
            appScope.launch {
                preferences.setSimulatedProPlan(planId)
            }
        }
        billingManager.startConnection()
    }
}
