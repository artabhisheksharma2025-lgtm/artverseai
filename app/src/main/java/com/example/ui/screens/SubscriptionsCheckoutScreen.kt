package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DateTimeUtils
import com.example.data.model.Course
import com.example.data.model.PlatformConfig
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.ui.components.StatusBadge

@Composable
fun SubscriptionsAndCheckoutScreen(
    profile: UserProfile?,
    config: PlatformConfig,
    plans: List<SubscriptionPlan>,
    checkoutCourse: Course?,
    onClearCheckoutCourse: () -> Unit,
    onCreateCourseOrder: (Course, String, String) -> Unit,
    onCreateSubscriptionOrder: (SubscriptionPlan, String, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var billingCycle by remember { mutableStateOf("MONTHLY") }
    var selectedMethod by remember { mutableStateOf("UPI") }
    var refNote by remember { mutableStateOf("") }
    val paymentMethods = listOf("UPI", "CARD", "NET_BANKING", "WALLET")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (checkoutCourse != null) "Course Checkout" else "Subscription Plans",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }

        // Honest Gateway Verification Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (config.paymentGatewayConfigured) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (config.paymentGatewayConfigured) "Payment Gateway Active: ${config.paymentGatewayName}"
                            else "Merchant Payment Gateway Pending Configuration",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Supported Indian methods: UPI, Credit Cards, Debit Cards, Net Banking & Wallets. Orders are never unlocked from client UI alone—they enter PENDING_GATEWAY until verified on the backend or approved in the Admin Payment Ledger.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Payment Method Selector
        item {
            Text("Select Indian Payment Method", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                paymentMethods.forEach { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method.replace("_", " ")) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = refNote,
                onValueChange = { refNote = it },
                label = { Text("UPI Transaction / Reference Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (checkoutCourse != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge("INDIVIDUAL COURSE CHECKOUT", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(checkoutCourse.title, style = MaterialTheme.typography.headlineSmall)
                        Text("Instructor: ${checkoutCourse.instructorName} • Access: ${checkoutCourse.durationDays} Days", style = MaterialTheme.typography.bodySmall)
                        Text("Payable Amount: ${DateTimeUtils.formatInr(checkoutCourse.priceInr)}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Includes automatic invoice generation and permanent progress preservation on expiry.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onCreateCourseOrder(checkoutCourse, selectedMethod, refNote)
                                    refNote = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("submit_course_order_button")
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Place Order (${DateTimeUtils.formatInr(checkoutCourse.priceInr)})")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Platform Subscriptions", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = billingCycle == "MONTHLY",
                        onClick = { billingCycle = "MONTHLY" },
                        label = { Text("Monthly") }
                    )
                    FilterChip(
                        selected = billingCycle == "YEARLY",
                        onClick = { billingCycle = "YEARLY" },
                        label = { Text("Yearly") }
                    )
                }
            }
            Text(
                text = "Note: Individual Masterclasses & separately paid courses are managed separately from subscriptions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(plans, key = { it.tier }) { plan ->
            val isCurrent = profile?.subscriptionPlan == plan.tier
            val price = if (billingCycle == "YEARLY") plan.yearlyPriceInr else plan.monthlyPriceInr
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (plan.tier == "PREMIUM") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(plan.name, style = MaterialTheme.typography.titleLarge)
                        if (isCurrent) {
                            StatusBadge("CURRENT PLAN", MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary)
                        }
                    }
                    Text(plan.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (price == 0L) "Free Forever" else "${DateTimeUtils.formatInr(price)} / ${if (billingCycle == "YEARLY") "year" else "month"}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    plan.benefits.forEach { benefit ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(benefit, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (price > 0L && !isCurrent) {
                        Button(
                            onClick = {
                                onCreateSubscriptionOrder(plan, billingCycle, selectedMethod, refNote)
                                refNote = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subscribe_${plan.tier}_button")
                        ) {
                            Text("Request ${plan.name} ($billingCycle)")
                        }
                    }
                }
            }
        }
    }
}
