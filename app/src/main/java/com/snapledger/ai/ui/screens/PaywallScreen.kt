package com.snapledger.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.snapledger.ai.billing.PaywallPlan
import com.snapledger.ai.ui.theme.EmeraldPrimary
import com.snapledger.ai.ui.theme.GoldAccent
import com.snapledger.ai.ui.theme.GoldBright

@Composable
fun PaywallScreen(
    plans: List<PaywallPlan>,
    activePlanId: String?,
    triggerReason: String?,
    isWideScreen: Boolean,
    onPurchase: (PaywallPlan) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPlan by remember(plans) {
        mutableStateOf(plans.firstOrNull { it.id == activePlanId } ?: plans.first())
    }

    val features = remember {
        listOf(
            "Unlimited on-device AI receipt & invoice scans",
            "Auto-detects tax write-offs & deductible rates",
            "One-tap CPA-ready CSV tax package exports",
            "6-month analytics & interactive tax simulator",
            "Seamless sync across Android phones & tablets",
            "Zero ads, zero watermarks, priority AI updates"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF041D17), Color(0xFF070C14), Color(0xFF0B1324))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isWideScreen) Modifier.widthIn(max = 900.dp).padding(24.dp)
                    else Modifier.fillMaxSize()
                ),
            shape = if (isWideScreen) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp),
            color = Color(0xFF0C1524)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                            Text("SNAPLEDGER PRO", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.8f))
                    }
                }

                val valueColumn: @Composable (Modifier) -> Unit = { mod ->
                    Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Pays for itself with your very first tax write-off.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )

                        if (!triggerReason.isNullOrBlank()) {
                            Surface(
                                color = EmeraldPrimary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = triggerReason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Social proof strip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(5) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "4.9 avg · Built for freelancers & SMBs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            features.forEach { feat ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldPrimary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(feat, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.92f))
                                }
                            }
                        }
                    }
                }

                val plansColumn: @Composable (Modifier) -> Unit = { mod ->
                    Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        plans.forEach { plan ->
                            PlanOptionCard(
                                plan = plan,
                                selected = selectedPlan.id == plan.id,
                                isActive = activePlanId == plan.id,
                                onClick = { selectedPlan = plan }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = { onPurchase(selectedPlan) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text(
                                text = if (selectedPlan.trialText != null) {
                                    "Start ${selectedPlan.trialText} · Then ${selectedPlan.priceDisplay}${selectedPlan.billingCycle}"
                                } else {
                                    "Continue · ${selectedPlan.priceDisplay} ${selectedPlan.billingCycle}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF022C22),
                                textAlign = TextAlign.Center
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onRestore) {
                                Text("Restore Purchases", color = Color.White.copy(alpha = 0.78f))
                            }
                            Text("·", color = Color.White.copy(alpha = 0.4f))
                            TextButton(onClick = onDismiss) {
                                Text("Continue Free", color = Color.White.copy(alpha = 0.78f))
                            }
                        }

                        Text(
                            text = "Subscriptions renew automatically via Google Play unless canceled at least 24h before the end of the billing period. Manage anytime in Play Store.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.52f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        valueColumn(Modifier.weight(1f))
                        plansColumn(Modifier.weight(1f))
                    }
                } else {
                    valueColumn(Modifier.fillMaxWidth())
                    plansColumn(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    plan: PaywallPlan,
    selected: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val borderColor = when {
        selected -> EmeraldPrimary
        plan.badge == "BEST VALUE" -> GoldAccent.copy(alpha = 0.6f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) EmeraldPrimary.copy(alpha = 0.14f) else Color(0xFF132034))
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(plan.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                val badgeLabel = if (isActive) "CURRENT" else plan.badge
                if (badgeLabel != null) {
                    Surface(
                        color = if (badgeLabel == "BEST VALUE") GoldAccent else EmeraldPrimary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0A0F14)
                        )
                    }
                }
            }
            Text(
                text = listOfNotNull(plan.trialText, plan.equivalentMonthly).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f)
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = plan.priceDisplay,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = plan.billingCycle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}
