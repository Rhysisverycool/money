package com.snapledger.ai.billing

/**
 * Product IDs must match your Google Play Console -> Monetize -> Subscriptions / In-app products.
 */
object BillingProducts {
    const val WEEKLY_PRO = "snapledger_pro_weekly"
    const val MONTHLY_PRO = "snapledger_pro_monthly"
    const val ANNUAL_PRO = "snapledger_pro_annual"
    const val LIFETIME_FOUNDER = "snapledger_pro_lifetime"

    val subscriptionIds = listOf(WEEKLY_PRO, MONTHLY_PRO, ANNUAL_PRO)
    val inAppIds = listOf(LIFETIME_FOUNDER)
}

data class PaywallPlan(
    val id: String,
    val title: String,
    val priceDisplay: String,
    val billingCycle: String,
    val equivalentMonthly: String,
    val badge: String? = null,
    val trialText: String? = null,
    val isSubscription: Boolean = true
)

data class BillingState(
    val isPro: Boolean = false,
    val activePlanId: String? = null,
    val isPlayBillingConnected: Boolean = false,
    val isUsingSimulator: Boolean = false,
    val availablePlans: List<PaywallPlan> = defaultPlans(),
    val statusMessage: String? = null
)

fun defaultPlans(): List<PaywallPlan> = listOf(
    PaywallPlan(
        id = BillingProducts.ANNUAL_PRO,
        title = "Annual Pro",
        priceDisplay = "$79.99",
        billingCycle = "/ year",
        equivalentMonthly = "$6.66/mo · Save 78%",
        badge = "BEST VALUE",
        trialText = "3-day free trial"
    ),
    PaywallPlan(
        id = BillingProducts.MONTHLY_PRO,
        title = "Monthly Pro",
        priceDisplay = "$14.99",
        billingCycle = "/ month",
        equivalentMonthly = "Cancel anytime",
        trialText = "3-day free trial"
    ),
    PaywallPlan(
        id = BillingProducts.WEEKLY_PRO,
        title = "Weekly Sprint",
        priceDisplay = "$6.99",
        billingCycle = "/ week",
        equivalentMonthly = "$29.99/mo equiv.",
        badge = "FLEXIBLE"
    ),
    PaywallPlan(
        id = BillingProducts.LIFETIME_FOUNDER,
        title = "Lifetime Founder",
        priceDisplay = "$199.99",
        billingCycle = "one-time",
        equivalentMonthly = "Pay once, keep forever",
        badge = "LIMITED",
        isSubscription = false
    )
)
