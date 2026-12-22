package com.snapledger.ai.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "snapledger_prefs")

data class UserPrefsState(
    val hasCompletedOnboarding: Boolean = false,
    val userRole: String = "Freelancer",
    val currency: String = "USD",
    val taxRatePercent: Int = 28,
    val monthlyBudget: Double = 3500.0,
    val scansUsedThisMonth: Int = 2,
    val lastScanMonthKey: String = currentMonthKey(),
    val simulatedProPlanId: String? = null,
    val darkMode: Boolean = true,
    val hasSeededSampleData: Boolean = false
)

fun currentMonthKey(): String {
    val cal = Calendar.getInstance()
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}"
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val USER_ROLE = stringPreferencesKey("user_role")
        val CURRENCY = stringPreferencesKey("currency")
        val TAX_RATE = intPreferencesKey("tax_rate_percent")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val SCANS_USED = intPreferencesKey("scans_used_month")
        val SCAN_MONTH = stringPreferencesKey("last_scan_month")
        val SIMULATED_PRO_PLAN = stringPreferencesKey("simulated_pro_plan")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SEEDED = booleanPreferencesKey("seeded_sample_data")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { prefs ->
        val thisMonth = currentMonthKey()
        val storedMonth = prefs[Keys.SCAN_MONTH] ?: thisMonth
        val scansUsed = if (storedMonth == thisMonth) prefs[Keys.SCANS_USED] ?: 0 else 0

        UserPrefsState(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            userRole = prefs[Keys.USER_ROLE] ?: "Freelancer",
            currency = prefs[Keys.CURRENCY] ?: "USD",
            taxRatePercent = prefs[Keys.TAX_RATE] ?: 28,
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 3500.0,
            scansUsedThisMonth = scansUsed,
            lastScanMonthKey = thisMonth,
            simulatedProPlanId = prefs[Keys.SIMULATED_PRO_PLAN],
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            hasSeededSampleData = prefs[Keys.SEEDED] ?: false
        )
    }

    suspend fun completeOnboarding(role: String, currency: String, taxRatePercent: Int) {
        context.dataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.USER_ROLE] = role
            it[Keys.CURRENCY] = currency
            it[Keys.TAX_RATE] = taxRatePercent.coerceIn(10, 50)
        }
    }

    suspend fun setCurrency(currency: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun setTaxRate(ratePercent: Int) {
        context.dataStore.edit { it[Keys.TAX_RATE] = ratePercent.coerceIn(10, 50) }
    }

    suspend fun setMonthlyBudget(budget: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = budget.coerceAtLeast(100.0) }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun incrementScanCount() {
        val thisMonth = currentMonthKey()
        context.dataStore.edit {
            val storedMonth = it[Keys.SCAN_MONTH] ?: thisMonth
            val current = if (storedMonth == thisMonth) it[Keys.SCANS_USED] ?: 0 else 0
            it[Keys.SCAN_MONTH] = thisMonth
            it[Keys.SCANS_USED] = current + 1
        }
    }

    suspend fun resetScanQuota() {
        context.dataStore.edit {
            it[Keys.SCAN_MONTH] = currentMonthKey()
            it[Keys.SCANS_USED] = 0
        }
    }

    suspend fun setSimulatedProPlan(planId: String?) {
        context.dataStore.edit {
            if (planId == null) {
                it.remove(Keys.SIMULATED_PRO_PLAN)
            } else {
                it[Keys.SIMULATED_PRO_PLAN] = planId
            }
        }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.SEEDED] = true }
    }
}
