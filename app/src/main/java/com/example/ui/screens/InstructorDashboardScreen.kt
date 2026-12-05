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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DateTimeUtils
import com.example.data.model.ALL_ART_CATEGORIES
import com.example.data.model.COURSE_DURATION_OPTIONS
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.CourseLevel
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstructorDashboardScreen(
    profile: UserProfile?,
    config: PlatformConfig,
    instructorCourses: List<Course>,
    instructorTransactions: List<PaymentTransaction>,
    withdrawals: List<WithdrawalRequest>,
    onCreateCourse: (
        title: String,
        subtitle: String,
        description: String,
        category: String,
        level: CourseLevel,
        accessType: CourseAccessType,
        priceInr: Long,
        durationDays: Long,
        masterclassFlag: Boolean,
        firstLessonTitle: String,
        firstLessonNotes: String
    ) -> Unit,
    onScheduleLiveClass: (String, String, String, Long, Boolean) -> Unit,
    onRequestWithdrawal: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("My Courses", "Create Course", "Live Class", "Earnings")

    val verifiedTransactions = instructorTransactions.filter { it.status == "VERIFIED" }
    val totalGross = verifiedTransactions.sumOf { it.amountInr }
    val totalEarnings = verifiedTransactions.sumOf { it.instructorEarningInr }
    val withdrawnPaid = withdrawals.filter { it.status == "PAID" || it.status == "APPROVED" }.sumOf { it.amountInr }
    val pendingBalance = (totalEarnings - withdrawnPaid).coerceAtLeast(0L)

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
                    Text("Instructor Studio", style = MaterialTheme.typography.headlineMedium)
                    Text("Verification: ${profile?.instructorStatus ?: "NONE"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                StatusBadge(
                    text = "${config.commissionPercent}% Platform Fee",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.height(8.dp))
            SecondaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPillCard("My Courses", "${instructorCourses.size}", Icons.Filled.MenuBook, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        MetricPillCard("Net Earnings", DateTimeUtils.formatInr(totalEarnings), Icons.Filled.AccountBalanceWallet, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                    }
                }
                if (instructorCourses.isEmpty()) {
                    item {
                        EmptyStudioCard("No Courses Created Yet", "Use the Create Course tab to submit a Free, Paid, or Masterclass course for Admin approval.")
                    }
                } else {
                    items(instructorCourses, key = { it.id }) { c ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(c.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusBadge(c.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text("${c.category} • ${DateTimeUtils.formatInr(c.priceInr)} • ${c.durationDays} days", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    var title by remember { mutableStateOf("") }
                    var subtitle by remember { mutableStateOf("") }
                    var desc by remember { mutableStateOf("") }
                    var category by remember { mutableStateOf(ALL_ART_CATEGORIES.first()) }
                    var level by remember { mutableStateOf(CourseLevel.BEGINNER) }
                    var accessType by remember { mutableStateOf(CourseAccessType.FREE) }
                    var priceText by remember { mutableStateOf("499") }
                    var selectedDuration by remember { mutableLongStateOf(30L) }
                    var customDurationText by remember { mutableStateOf("45") }
                    var useCustomDuration by remember { mutableStateOf(false) }
                    var isMasterclass by remember { mutableStateOf(false) }
                    var lessonTitle by remember { mutableStateOf("1. Foundations & Materials") }
                    var lessonNotes by remember { mutableStateOf("") }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Publish New Art Course", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Short Subtitle") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                            Text("Category", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ALL_ART_CATEGORIES) { cat ->
                                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                                }
                            }

                            Text("Level & Access Type", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CourseLevel.entries.forEach { lvl ->
                                    FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl.label) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CourseAccessType.entries.forEach { acc ->
                                    FilterChip(selected = accessType == acc, onClick = { accessType = acc }, label = { Text(acc.label) })
                                }
                            }

                            if (accessType != CourseAccessType.FREE) {
                                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter(Char::isDigit) }, label = { Text("Course Price (INR ₹)") }, modifier = Modifier.fillMaxWidth())
                            }

                            Text("Access Duration (Days)", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(COURSE_DURATION_OPTIONS) { days ->
                                    FilterChip(
                                        selected = !useCustomDuration && selectedDuration == days,
                                        onClick = { useCustomDuration = false; selectedDuration = days },
                                        label = { Text("${days}d") }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = useCustomDuration,
                                        onClick = { useCustomDuration = true },
                                        label = { Text("Custom") }
                                    )
                                }
                            }
                            if (useCustomDuration) {
                                OutlinedTextField(value = customDurationText, onValueChange = { customDurationText = it.filter(Char::isDigit) }, label = { Text("Custom Duration (Days)") }, modifier = Modifier.fillMaxWidth())
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Special Masterclass (Sold Separately)", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = isMasterclass, onCheckedChange = { isMasterclass = it })
                            }

                            OutlinedTextField(value = lessonTitle, onValueChange = { lessonTitle = it }, label = { Text("First Lesson Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lessonNotes, onValueChange = { lessonNotes = it }, label = { Text("First Lesson Step Notes") }, modifier = Modifier.fillMaxWidth())

                            Button(
                                onClick = {
                                    val dur = if (useCustomDuration) customDurationText.toLongOrNull() ?: 30L else selectedDuration
                                    val price = if (accessType == CourseAccessType.FREE) 0L else priceText.toLongOrNull() ?: 499L
                                    if (title.isNotBlank()) {
                                        onCreateCourse(title, subtitle, desc, category, level, accessType, price, dur, isMasterclass, lessonTitle, lessonNotes)
                                        title = ""; subtitle = ""; desc = ""; lessonNotes = ""
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_instructor_course_button")
                            ) {
                                Text("Submit Course")
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    var liveTitle by remember { mutableStateOf("") }
                    var liveDesc by remember { mutableStateOf("") }
                    var liveCat by remember { mutableStateOf(ALL_ART_CATEGORIES.first()) }
                    var recEnabled by remember { mutableStateOf(true) }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Schedule Live Art Class", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = liveTitle, onValueChange = { liveTitle = it }, label = { Text("Session Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = liveDesc, onValueChange = { liveDesc = it }, label = { Text("What will you demonstrate?") }, modifier = Modifier.fillMaxWidth())
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ALL_ART_CATEGORIES.take(8)) { cat ->
                                    FilterChip(selected = liveCat == cat, onClick = { liveCat = cat }, label = { Text(cat) })
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Enable Optional Session Recording", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = recEnabled, onCheckedChange = { recEnabled = it })
                            }
                            Button(
                                onClick = {
                                    if (liveTitle.isNotBlank()) {
                                        onScheduleLiveClass(liveTitle, liveDesc, liveCat, 60L, recEnabled)
                                        liveTitle = ""; liveDesc = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Schedule Live Class")
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    var withdrawAmt by remember { mutableStateOf("500") }
                    var payoutDest by remember { mutableStateOf("") }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Revenue & Commission Ledger", style = MaterialTheme.typography.titleMedium)
                            Text("Gross Course Sales: ${DateTimeUtils.formatInr(totalGross)}", style = MaterialTheme.typography.bodyMedium)
                            Text("Your Net Earnings (${100 - config.commissionPercent}%): ${DateTimeUtils.formatInr(totalEarnings)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text("Completed Payouts: ${DateTimeUtils.formatInr(withdrawnPaid)}", style = MaterialTheme.typography.bodySmall)
                            Text("Available Pending Balance: ${DateTimeUtils.formatInr(pendingBalance)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)

                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(value = withdrawAmt, onValueChange = { withdrawAmt = it.filter(Char::isDigit) }, label = { Text("Withdrawal Amount (Min ₹100)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = payoutDest, onValueChange = { payoutDest = it }, label = { Text("UPI ID or Bank Account") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    val amt = withdrawAmt.toLongOrNull() ?: 0L
                                    if (amt >= 100L && payoutDest.isNotBlank()) {
                                        onRequestWithdrawal(amt, payoutDest)
                                        payoutDest = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Request Withdrawal")
                            }
                        }
                    }
                }
                items(withdrawals, key = { it.id }) { w ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(DateTimeUtils.formatInr(w.amountInr), style = MaterialTheme.typography.titleSmall)
                                Text(w.payoutDestination, style = MaterialTheme.typography.bodySmall)
                            }
                            StatusBadge(w.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }
}
