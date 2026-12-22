package com.snapledger.ai.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.snapledger.ai.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Production Google Play Billing v7 manager with automatic acknowledgement,
 * restore purchases, real dynamic pricing lookup, and a debug-only simulator
 * so you can test the entire paywall funnel before publishing to Play Console.
 */
class BillingManager(
    context: Context,
    private val onSimulatedPurchase: (String?) -> Unit
) : PurchasesUpdatedListener {

    private val _billingState = MutableStateFlow(BillingState())
    val billingState: StateFlow<BillingState> = _billingState.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryProductsAndPurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _billingState.update { it.copy(isPlayBillingConnected = true) }
                    queryProductsAndPurchases()
                } else {
                    _billingState.update {
                        it.copy(
                            isPlayBillingConnected = false,
                            isUsingSimulator = BuildConfig.ENABLE_BILLING_SIMULATOR
                        )
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _billingState.update { it.copy(isPlayBillingConnected = false) }
            }
        })
    }

    fun applySimulatedProPlan(planId: String?) {
        if (!BuildConfig.ENABLE_BILLING_SIMULATOR) return
        if (planId != null) {
            _billingState.update {
                it.copy(
                    isPro = true,
                    activePlanId = planId,
                    isUsingSimulator = true
                )
            }
        } else if (!_billingState.value.isPlayBillingConnected) {
            _billingState.update {
                it.copy(
                    isPro = false,
                    activePlanId = null,
                    isUsingSimulator = true
                )
            }
        }
    }

    private fun queryProductsAndPurchases() {
        val subsProducts = BillingProducts.subscriptionIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val inAppProducts = BillingProducts.inAppIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        if (subsProducts.isNotEmpty()) {
            billingClient.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(subsProducts).build()
            ) { result, details ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK && details.isNotEmpty()) {
                    details.forEach { productDetailsMap[it.productId] = it }
                    mergeDynamicPrices()
                }
            }
        }

        if (inAppProducts.isNotEmpty()) {
            billingClient.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(inAppProducts).build()
            ) { result, details ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK && details.isNotEmpty()) {
                    details.forEach { productDetailsMap[it.productId] = it }
                    mergeDynamicPrices()
                }
            }
        }

        restorePurchases()
    }

    private fun mergeDynamicPrices() {
        val updated = defaultPlans().map { plan ->
            val details = productDetailsMap[plan.id] ?: return@map plan
            if (plan.isSubscription) {
                val offer = details.subscriptionOfferDetails?.firstOrNull()
                val formatted = offer?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
                if (formatted != null) plan.copy(priceDisplay = formatted) else plan
            } else {
                val formatted = details.oneTimePurchaseOfferDetails?.formattedPrice
                if (formatted != null) plan.copy(priceDisplay = formatted) else plan
            }
        }
        _billingState.update { it.copy(availablePlans = updated) }
    }

    fun launchPurchase(activity: Activity, plan: PaywallPlan) {
        val details = productDetailsMap[plan.id]
        if (details != null && billingClient.isReady) {
            val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)

            if (plan.isSubscription) {
                val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                if (offerToken != null) {
                    productParamsBuilder.setOfferToken(offerToken)
                }
            }

            val params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                .build()

            val result = billingClient.launchBillingFlow(activity, params)
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                _billingState.update {
                    it.copy(statusMessage = "Purchase could not start: ${result.debugMessage}")
                }
            }
            return
        }

        // Debug / local testing fallback when Play Console products aren't uploaded yet
        if (BuildConfig.ENABLE_BILLING_SIMULATOR) {
            onSimulatedPurchase(plan.id)
            _billingState.update {
                it.copy(
                    isPro = true,
                    activePlanId = plan.id,
                    isUsingSimulator = true,
                    statusMessage = "Demo Pro unlocked (${plan.title}). Connect Play Console IDs for live billing."
                )
            }
        } else {
            _billingState.update {
                it.copy(statusMessage = "Store unavailable right now. Please try again.")
            }
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _billingState.update {
                it.copy(statusMessage = "Checked local entitlements. Connect Google Play to restore live plans.")
            }
            return
        }

        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, notifyIfEmpty = false)
            }
        }

        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, notifyIfEmpty = false)
            }
        }
    }

    fun cancelSimulatedPro() {
        if (BuildConfig.ENABLE_BILLING_SIMULATOR) {
            onSimulatedPurchase(null)
            _billingState.update {
                it.copy(
                    isPro = false,
                    activePlanId = null,
                    statusMessage = "Switched back to Free tier (Demo mode)."
                )
            }
        }
    }

    fun clearStatusMessage() {
        _billingState.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    handlePurchases(purchases, notifyIfEmpty = false)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.update { it.copy(statusMessage = "Checkout canceled.") }
            }
            else -> {
                _billingState.update { it.copy(statusMessage = "Billing error: ${result.debugMessage}") }
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, notifyIfEmpty: Boolean) {
        val active = purchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (active == null) {
            if (notifyIfEmpty) {
                _billingState.update { it.copy(statusMessage = "No active purchases found.") }
            }
            return
        }

        if (!active.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(active.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { }
        }

        val planId = active.products.firstOrNull()
        _billingState.update {
            it.copy(
                isPro = true,
                activePlanId = planId,
                isUsingSimulator = false,
                statusMessage = "SnapLedger Pro is now active!"
            )
        }
    }

    fun destroy() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
