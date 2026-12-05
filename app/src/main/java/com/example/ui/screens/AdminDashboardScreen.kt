package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DateTimeUtils
import com.example.data.model.Course
import com.example.data.model.CourseStatus
import com.example.data.model.LiveClass
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    currentProfile: UserProfile?,
    config: PlatformConfig,
    plans: List<SubscriptionPlan>,
    users: List<UserProfile>,
    allCourses: List<Course>,
    allLiveClasses: List<LiveClass>,
    allTransactions: List<PaymentTransaction>,
    withdrawals: List<WithdrawalRequest>,
    onUpdateUser: (UserProfile, UserRole?, Boolean?, String?) -> Unit,
    onUpdateCourse: (Course, CourseStatus, Boolean, Long, Long, List<String>) -> Unit,
    onSaveConfig: (PlatformConfig) -> Unit,
    onSavePlan: (SubscriptionPlan) -> Unit,
    onVerifyTransaction: (PaymentTransaction) -> Unit,
    onRefundTransaction: (String) -> Unit,
    onUpdateWithdrawal: (String, String) -> Unit,
    onUpdateLiveClass: (LiveClass, String, String) -> Unit,
    onPublishStarterCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Users", "Courses", "Plans & AI", "Payments", "Live & Site")
    val isSuperAdmin = currentProfile?.parsedRole == UserRole.SUPER_ADMIN

    val pendingInstructors = users.count { it.instructorStatus == "PENDING" }
    val pendingCourses = allCourses.count { it.parsedStatus == CourseStatus.PENDING_APPROVAL }
    val pendingPayments = allTransactions.count { it.status == "PENDING_GATEWAY" }
    val verifiedRevenue = allTransactions.filter { it.status == "VERIFIED" }.sumOf { it.amountInr }
    val platformCommission = allTransactions.filter { it.status == "VERIFIED" }.sumOf { it.platformCommissionInr }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isSuperAdmin) "Super Admin Console" else "Admin Console",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Signed in as ${currentProfile?.email.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                StatusBadge(
                    text = currentProfile?.parsedRole?.label ?: "Admin",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.height(8.dp))
            SecondaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, label ->
                    val badge = when (idx) {
                        1 -> if (pendingInstructors > 0) "$label ($pendingInstructors)" else label
                        2 -> if (pendingCourses > 0) "$label ($pendingCourses)" else label
                        4 -> if (pendingPayments > 0) "$label ($pendingPayments)" else label
                        else -> label
                    }
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(badge) }
                    )
                }
            }
        }

        when (selectedTab) {
            // 0. OVERVIEW
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricPillCard("Total Users", "${users.size}", Icons.Filled.Group, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricPillCard("Total Courses", "${allCourses.size}", Icons.Filled.MenuBook, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricPillCard("Verified Sales", DateTimeUtils.formatInr(verifiedRevenue), Icons.Filled.Payments, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            MetricPillCard("Platform Fees", DateTimeUtils.formatInr(platformCommission), Icons.Filled.AccountBalance, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Pending Review Queues", style = MaterialTheme.typography.titleMedium)
                            }
                            Text("• Pending Instructor Verifications: $pendingInstructors", style = MaterialTheme.typography.bodySmall)
                            Text("• Pending Course Approvals: $pendingCourses", style = MaterialTheme.typography.bodySmall)
                            Text("• Pending Payment Verifications: $pendingPayments", style = MaterialTheme.typography.bodySmall)
                            Text("• Pending Withdrawals: ${withdrawals.count { it.status == "PENDING" }}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Catalog Bootstrap & Sync", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Publish starter courses, lessons, subscription plans, live studio classes, and default platform config directly into Cloud Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onPublishStarterCatalog,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("publish_starter_catalog_button")
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Publish Starter Catalog to Firestore")
                            }
                        }
                    }
                }
            }

            // 1. USERS & INSTRUCTOR VERIFICATION
            1 -> {
                if (users.isEmpty()) {
                    item { EmptyStudioCard("No Users Loaded", "Registered user profiles will appear here.") }
                } else {
                    items(users, key = { it.userId.ifBlank { it.id } }) { u ->
                        val isSelf = u.userId == currentProfile?.userId
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName.ifBlank { "Unnamed User" }, style = MaterialTheme.typography.titleMedium)
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusBadge(
                                        text = if (u.suspendedFlag) "SUSPENDED" else u.parsedRole.label,
                                        containerColor = if (u.suspendedFlag) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = if (u.suspendedFlag) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "Plan: ${u.subscriptionPlan} • Instructor Status: ${u.instructorStatus}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (u.instructorSpecialty.isNotBlank()) {
                                    Text("Specialty: ${u.instructorSpecialty}", style = MaterialTheme.typography.bodySmall)
                                }

                                if (u.instructorStatus == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onUpdateUser(u, UserRole.INSTRUCTOR, null, "VERIFIED") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Verify Instructor")
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateUser(u, null, null, "REJECTED") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reject")
                                        }
                                    }
                                }

                                if (!isSelf && u.parsedRole != UserRole.SUPER_ADMIN) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onUpdateUser(u, null, !u.suspendedFlag, null) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (u.suspendedFlag) "Unsuspend" else "Suspend")
                                        }
                                        if (isSuperAdmin) {
                                            val nextRole = when (u.parsedRole) {
                                                UserRole.STUDENT -> UserRole.INSTRUCTOR
                                                UserRole.INSTRUCTOR -> UserRole.ADMIN
                                                UserRole.ADMIN -> UserRole.STUDENT
                                                UserRole.SUPER_ADMIN -> UserRole.SUPER_ADMIN
                                            }
                                            OutlinedButton(
                                                onClick = { onUpdateUser(u, nextRole, null, if (nextRole == UserRole.INSTRUCTOR) "VERIFIED" else null) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Set ${nextRole.label}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. COURSE APPROVALS & MANAGEMENT
            2 -> {
                if (allCourses.isEmpty()) {
                    item {
                        EmptyStudioCard(
                            title = "No Firestore Courses Yet",
                            message = "Publish the starter catalog from the Overview tab or wait for instructors to submit courses."
                        )
                    }
                } else {
                    items(allCourses, key = { it.id }) { c ->
                        var priceText by remember(c.id, c.priceInr) { mutableStateOf(c.priceInr.toString()) }
                        var durationText by remember(c.id, c.durationDays) { mutableStateOf(c.durationDays.toString()) }
                        var featured by remember(c.id, c.featuredFlag) { mutableStateOf(c.featuredFlag) }
                        var plansIncluded by remember(c.id, c.includedInPlans) { mutableStateOf(c.includedInPlans.toSet()) }

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.title, style = MaterialTheme.typography.titleMedium)
                                        Text("By ${c.instructorName} • ${c.category} • ${c.accessType}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadge(
                                        text = c.status,
                                        containerColor = when (c.parsedStatus) {
                                            CourseStatus.APPROVED -> MaterialTheme.colorScheme.tertiaryContainer
                                            CourseStatus.PENDING_APPROVAL -> MaterialTheme.colorScheme.secondaryContainer
                                            CourseStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                                        },
                                        contentColor = when (c.parsedStatus) {
                                            CourseStatus.APPROVED -> MaterialTheme.colorScheme.onTertiaryContainer
                                            CourseStatus.PENDING_APPROVAL -> MaterialTheme.colorScheme.onSecondaryContainer
                                            CourseStatus.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
                                        }
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = priceText,
                                        onValueChange = { priceText = it.filter(Char::isDigit) },
                                        label = { Text("Price (₹)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = durationText,
                                        onValueChange = { durationText = it.filter(Char::isDigit) },
                                        label = { Text("Days Access") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Featured on Marketplace", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = featured, onCheckedChange = { featured = it })
                                }

                                if (!c.masterclassFlag) {
                                    Text("Included in Subscription Plans:", style = MaterialTheme.typography.labelSmall)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(SubscriptionTier.entries) { tier ->
                                            val active = plansIncluded.contains(tier.name)
                                            FilterChip(
                                                selected = active,
                                                onClick = {
                                                    plansIncluded = if (active) plansIncluded - tier.name else plansIncluded + tier.name
                                                },
                                                label = { Text(tier.name) }
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onUpdateCourse(
                                                c,
                                                CourseStatus.APPROVED,
                                                featured,
                                                priceText.toLongOrNull() ?: c.priceInr,
                                                durationText.toLongOrNull()?.coerceAtLeast(1L) ?: c.durationDays,
                                                plansIncluded.toList()
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Approve & Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateCourse(
                                                c,
                                                CourseStatus.REJECTED,
                                                false,
                                                priceText.toLongOrNull() ?: c.priceInr,
                                                durationText.toLongOrNull()?.coerceAtLeast(1L) ?: c.durationDays,
                                                plansIncluded.toList()
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. SUBSCRIPTION PLANS & AI QUOTA CONTROLS
            3 -> {
                item {
                    var freeAiLimitText by remember(config.freeDailyAiLimit) { mutableStateOf(config.freeDailyAiLimit.toString()) }
                    var commissionText by remember(config.commissionPercent) { mutableStateOf(config.commissionPercent.toString()) }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Global AI Limits & Instructor Commission", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = freeAiLimitText,
                                    onValueChange = { freeAiLimitText = it.filter(Char::isDigit) },
                                    label = { Text("Free Plan AI Limit / 24h") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = commissionText,
                                    onValueChange = { commissionText = it.filter(Char::isDigit) },
                                    label = { Text("Commission %") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    onSaveConfig(
                                        config.copy(
                                            freeDailyAiLimit = freeAiLimitText.toLongOrNull()?.coerceIn(0L, 100L) ?: 1L,
                                            commissionPercent = commissionText.toLongOrNull()?.coerceIn(0L, 90L) ?: 20L
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Quota & Commission")
                            }
                        }
                    }
                }

                items(plans, key = { it.tier }) { plan ->
                    var monthlyText by remember(plan.tier, plan.monthlyPriceInr) { mutableStateOf(plan.monthlyPriceInr.toString()) }
                    var yearlyText by remember(plan.tier, plan.yearlyPriceInr) { mutableStateOf(plan.yearlyPriceInr.toString()) }
                    var dailyAiText by remember(plan.tier, plan.dailyAiLimit) { mutableStateOf(plan.dailyAiLimit.toString()) }
                    var unlimitedAi by remember(plan.tier, plan.unlimitedAiFlag) { mutableStateOf(plan.unlimitedAiFlag) }
                    var taglineText by remember(plan.tier, plan.tagline) { mutableStateOf(plan.tagline) }
                    var benefitsText by remember(plan.tier, plan.benefits) { mutableStateOf(plan.benefits.joinToString("\n")) }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(plan.name, style = MaterialTheme.typography.titleMedium)
                                StatusBadge(plan.tier, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            OutlinedTextField(value = taglineText, onValueChange = { taglineText = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = monthlyText, onValueChange = { monthlyText = it.filter(Char::isDigit) }, label = { Text("Monthly ₹") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = yearlyText, onValueChange = { yearlyText = it.filter(Char::isDigit) }, label = { Text("Yearly ₹") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = dailyAiText, onValueChange = { dailyAiText = it.filter(Char::isDigit) }, label = { Text("Daily AI") }, modifier = Modifier.weight(0.9f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Unlimited AI Analysis", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = unlimitedAi, onCheckedChange = { unlimitedAi = it })
                            }
                            OutlinedTextField(
                                value = benefitsText,
                                onValueChange = { benefitsText = it },
                                label = { Text("Benefits (one per line)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSavePlan(
                                        plan.copy(
                                            tagline = taglineText,
                                            monthlyPriceInr = monthlyText.toLongOrNull() ?: plan.monthlyPriceInr,
                                            yearlyPriceInr = yearlyText.toLongOrNull() ?: plan.yearlyPriceInr,
                                            dailyAiLimit = dailyAiText.toLongOrNull() ?: plan.dailyAiLimit,
                                            unlimitedAiFlag = unlimitedAi,
                                            benefits = benefitsText.lines().map { it.trim() }.filter { it.isNotBlank() }
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save ${plan.name}")
                            }
                        }
                    }
                }
            }

            // 4. PAYMENT LEDGER, VERIFICATIONS, REFUNDS & WITHDRAWALS
            4 -> {
                item {
                    Text("Orders & Payment Ledger (${allTransactions.size})", style = MaterialTheme.typography.titleLarge)
                }
                if (allTransactions.isEmpty()) {
                    item { EmptyStudioCard("No Transactions Recorded", "Student checkout orders and invoices will appear here for verification.") }
                } else {
                    items(allTransactions, key = { it.id }) { tx ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${tx.itemTitle} (${tx.itemType})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadge(
                                        text = tx.status,
                                        containerColor = when (tx.status) {
                                            "VERIFIED" -> MaterialTheme.colorScheme.tertiaryContainer
                                            "PENDING_GATEWAY" -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> MaterialTheme.colorScheme.errorContainer
                                        },
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text("${tx.userEmail} • ${tx.invoiceNumber} • ${tx.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Amount: ${DateTimeUtils.formatInr(tx.amountInr)} • Fee: ${DateTimeUtils.formatInr(tx.platformCommissionInr)} • Ref: ${tx.gatewayRef}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (tx.status == "PENDING_GATEWAY") {
                                        Button(
                                            onClick = { onVerifyTransaction(tx) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("verify_tx_${tx.id}")
                                        ) {
                                            Text("Verify & Unlock")
                                        }
                                    }
                                    if (tx.status == "REFUND_REQUESTED" || tx.status == "VERIFIED") {
                                        OutlinedButton(
                                            onClick = { onRefundTransaction(tx.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Process Refund")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Instructor Withdrawal Requests (${withdrawals.size})", style = MaterialTheme.typography.titleLarge)
                }
                if (withdrawals.isEmpty()) {
                    item { EmptyStudioCard("No Withdrawal Requests", "Instructor payout requests appear here.") }
                } else {
                    items(withdrawals, key = { it.id }) { w ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${w.instructorName} • ${DateTimeUtils.formatInr(w.amountInr)}", style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(w.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text("Destination: ${w.payoutDestination}", style = MaterialTheme.typography.bodySmall)
                                if (w.status == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onUpdateWithdrawal(w.id, "PAID") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Mark Paid")
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateWithdrawal(w.id, "REJECTED") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. LIVE CLASSES & WEBSITE / GATEWAY SETTINGS
            5 -> {
                item {
                    var heroTitle by remember(config.heroBannerTitle) { mutableStateOf(config.heroBannerTitle) }
                    var heroSub by remember(config.heroBannerSubtitle) { mutableStateOf(config.heroBannerSubtitle) }
                    var announce by remember(config.announcementBanner) { mutableStateOf(config.announcementBanner) }
                    var gwName by remember(config.paymentGatewayName) { mutableStateOf(config.paymentGatewayName) }
                    var gwActive by remember(config.paymentGatewayConfigured) { mutableStateOf(config.paymentGatewayConfigured) }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Banners & Payment Gateway Settings", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = heroTitle, onValueChange = { heroTitle = it }, label = { Text("Hero Banner Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = heroSub, onValueChange = { heroSub = it }, label = { Text("Hero Subtitle") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = announce, onValueChange = { announce = it }, label = { Text("Announcement Banner") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = gwName, onValueChange = { gwName = it }, label = { Text("Payment Gateway Provider Label") }, modifier = Modifier.fillMaxWidth())
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Merchant Gateway Configured", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = gwActive, onCheckedChange = { gwActive = it })
                            }
                            Button(
                                onClick = {
                                    onSaveConfig(
                                        config.copy(
                                            heroBannerTitle = heroTitle,
                                            heroBannerSubtitle = heroSub,
                                            announcementBanner = announce,
                                            paymentGatewayName = gwName,
                                            paymentGatewayConfigured = gwActive
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Site & Gateway Config")
                            }
                        }
                    }
                }

                item {
                    Text("Live Classes Moderation (${allLiveClasses.size})", style = MaterialTheme.typography.titleLarge)
                }
                items(allLiveClasses, key = { it.id }) { lc ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lc.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusBadge("${lc.approvalStatus} • ${lc.status}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text("Instructor: ${lc.instructorName} • ${lc.category}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onUpdateLiveClass(lc, "LIVE", "APPROVED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Go Live")
                                }
                                OutlinedButton(
                                    onClick = { onUpdateLiveClass(lc, "COMPLETED", "APPROVED") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Complete")
                                }
                                OutlinedButton(
                                    onClick = { onUpdateLiveClass(lc, "UPCOMING", "APPROVED") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
