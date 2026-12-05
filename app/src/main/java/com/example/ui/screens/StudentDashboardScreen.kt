package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CertificatePdfExporter
import com.example.core.DateTimeUtils
import com.example.data.model.AiAnalysisRecord
import com.example.data.model.AppNotification
import com.example.data.model.CatalogSeedData
import com.example.data.model.Certificate
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.CourseEnrollment
import com.example.data.model.LiveClass
import com.example.data.model.PaymentTransaction
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusBadge
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(
    profile: UserProfile?,
    courses: List<Course>,
    recentCourseIds: List<String>,
    enrollments: List<CourseEnrollment>,
    liveClasses: List<LiveClass>,
    aiHistory: List<AiAnalysisRecord>,
    certificates: List<Certificate>,
    notifications: List<AppNotification>,
    transactions: List<PaymentTransaction>,
    onCourseClick: (Course) -> Unit,
    onRenewFreeCourse: (Course) -> Unit,
    onRenewPaidCheckout: (Course) -> Unit,
    onOpenSubscriptions: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onRequestRefund: (String) -> Unit,
    onSaveProfile: (String, String, String, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onApplyInstructor: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Courses", "Certificates", "Payments", "Alerts", "Profile")

    var pendingPdfCert by remember { mutableStateOf<Certificate?>(null) }
    val createPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val cert = pendingPdfCert
        if (uri != null && cert != null) {
            scope.launch {
                CertificatePdfExporter.writeCertificatePdf(context, uri, cert)
                    .onSuccess { onShowMessage("Certificate PDF saved!") }
                    .onFailure { onShowMessage(it.localizedMessage ?: "Failed to save PDF.") }
            }
        }
        pendingPdfCert = null
    }

    val savedLessonsCount = enrollments.sumOf { it.savedLessonIds.size }
    val unreadNotifications = notifications.count { !it.readFlag }
    val recentCourses = recentCourseIds.mapNotNull { id -> courses.firstOrNull { it.id == id } }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, ${profile?.displayName ?: "Artist"}",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${profile?.parsedRole?.label ?: "Student"} • ${profile?.parsedTier?.label ?: "Free Plan"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }

        item {
            SecondaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, label ->
                    val badgeLabel = if (idx == 4 && unreadNotifications > 0) "$label ($unreadNotifications)" else label
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(badgeLabel) }
                    )
                }
            }
        }

        when (selectedTab) {
            // OVERVIEW
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricPillCard(
                            label = "Enrolled Courses",
                            value = "${enrollments.size}",
                            icon = Icons.Filled.School,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPillCard(
                            label = "Saved Lessons",
                            value = "$savedLessonsCount",
                            icon = Icons.Filled.WorkspacePremium,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Active Subscription
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("My Active Subscription", style = MaterialTheme.typography.titleMedium)
                                StatusBadge(
                                    text = profile?.parsedTier?.label ?: "Free Plan",
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            if (profile?.subscriptionExpiresAt != null) {
                                val subDays = DateTimeUtils.remainingDays(profile.subscriptionExpiresAt)
                                Text("Cycle: ${profile.subscriptionBillingCycle} • $subDays days remaining", style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text("Free Plan includes 1 AI Drawing Analysis every 24 hours.", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = onOpenSubscriptions) {
                                Text("Manage / Upgrade Plan")
                            }
                        }
                    }
                }

                // Recently Viewed
                if (recentCourses.isNotEmpty()) {
                    item {
                        Text("Recently Viewed Courses", style = MaterialTheme.typography.titleLarge)
                    }
                    items(recentCourses, key = { "rec_${it.id}" }) { c ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCourseClick(c) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${c.category} • ${c.instructorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(DateTimeUtils.formatInr(c.priceInr), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                // Upcoming Live Classes
                item {
                    Text("Upcoming Live Classes", style = MaterialTheme.typography.titleLarge)
                }
                items(liveClasses.take(3), key = { "dash_lc_${it.id}" }) { lc ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(lc.title, style = MaterialTheme.typography.titleSmall)
                            Text("${lc.status} • ${lc.instructorName} • ${DateTimeUtils.formatDateMillis(lc.scheduledAtMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Recent AI Drawing Analysis History
                item {
                    Text("Recent AI Drawing Analyses (${aiHistory.size})", style = MaterialTheme.typography.titleLarge)
                }
                if (aiHistory.isEmpty()) {
                    item {
                        EmptyStudioCard("No AI Reports Yet", "Visit the AI Mentor tab to analyze your first drawing.")
                    }
                } else {
                    items(aiHistory.take(3), key = { "dash_ai_${it.id}" }) { rec ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                    Text(rec.encouragingSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                StatusBadge("${rec.overallScore}/100", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }

            // MY COURSES & EXPIRY
            1 -> {
                if (enrollments.isEmpty()) {
                    item {
                        EmptyStudioCard("No Enrolled Courses Yet", "Explore our marketplace and enroll in a free or paid course to track progress.")
                    }
                } else {
                    items(enrollments, key = { it.courseId }) { enr ->
                        val course = courses.firstOrNull { it.id == enr.courseId }
                        val expired = DateTimeUtils.isExpired(enr.expiresAt)
                        val daysLeft = DateTimeUtils.remainingDays(enr.expiresAt)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = course != null) { if (course != null) onCourseClick(course) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(enr.courseTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusBadge(
                                        text = if (expired) "Expired" else "$daysLeft d left",
                                        containerColor = if (expired) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = if (expired) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (enr.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${enr.progressPercent}% complete • ${enr.completedLessonIds.size} lessons done • ${enr.savedLessonIds.size} saved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (expired && course != null) {
                                    Button(
                                        onClick = {
                                            if (course.parsedAccessType == CourseAccessType.FREE || course.priceInr == 0L) {
                                                onRenewFreeCourse(course)
                                            } else {
                                                onRenewPaidCheckout(course)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Renew Course (Progress Preserved)")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CERTIFICATES
            2 -> {
                if (certificates.isEmpty()) {
                    item {
                        EmptyStudioCard(
                            title = "No Certificates Yet",
                            message = "Complete 100% of a course's lessons to unlock a verified PDF certificate."
                        )
                    }
                } else {
                    items(certificates, key = { it.id }) { cert ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(cert.courseTitle, style = MaterialTheme.typography.titleMedium)
                                Text("Awarded to: ${cert.studentName}", style = MaterialTheme.typography.bodySmall)
                                Text("Instructor: ${cert.instructorName} • Date: ${cert.completionDateLabel}", style = MaterialTheme.typography.bodySmall)
                                Text("Verification Code: ${cert.verificationCode}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Button(
                                    onClick = {
                                        pendingPdfCert = cert
                                        createPdfLauncher.launch("Atelier_Certificate_${cert.verificationCode}.pdf")
                                    },
                                    modifier = Modifier.testTag("download_certificate_${cert.id}")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Download Certificate PDF")
                                }
                            }
                        }
                    }
                }
            }

            // PAYMENT HISTORY
            3 -> {
                if (transactions.isEmpty()) {
                    item {
                        EmptyStudioCard("No Transactions Yet", "Your course purchases, subscription orders, and invoices appear here.")
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tx.itemTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadge(tx.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text("Invoice: ${tx.invoiceNumber} • ${tx.paymentMethod} • ${DateTimeUtils.formatInr(tx.amountInr)}", style = MaterialTheme.typography.bodySmall)
                                Text(tx.gatewayRef, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (tx.status == "VERIFIED" && tx.amountInr > 0L) {
                                    OutlinedButton(onClick = { onRequestRefund(tx.id) }) {
                                        Text("Request Refund")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // NOTIFICATIONS
            4 -> {
                if (notifications.isEmpty()) {
                    item {
                        EmptyStudioCard("All Caught Up", "Course expiry reminders, live class alerts, and certificate notifications appear here.")
                    }
                } else {
                    items(notifications, key = { it.id }) { n ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (n.readFlag) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!n.readFlag) onMarkNotificationRead(n.id) }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            // PROFILE, NOTIFICATIONS PREFS & INSTRUCTOR APPLICATION
            5 -> {
                item {
                    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
                    var phoneInput by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
                    var bioInput by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
                    var nExpiry by remember(profile?.notifyCourseExpiry) { mutableStateOf(profile?.notifyCourseExpiry ?: true) }
                    var nLive by remember(profile?.notifyLiveClasses) { mutableStateOf(profile?.notifyLiveClasses ?: true) }
                    var nAi by remember(profile?.notifyAiReports) { mutableStateOf(profile?.notifyAiReports ?: true) }
                    var nAnnounce by remember(profile?.notifyAnnouncements) { mutableStateOf(profile?.notifyAnnouncements ?: true) }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("My Profile & Notification Preferences", style = MaterialTheme.typography.titleMedium)
                            }
                            Text("Email: ${profile?.email.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bioInput, onValueChange = { bioInput = it }, label = { Text("Bio & Artistic Goals") }, modifier = Modifier.fillMaxWidth())

                            PrefSwitch("Course & Subscription Expiry Reminders", nExpiry) { nExpiry = it }
                            PrefSwitch("Live Class Reminders", nLive) { nLive = it }
                            PrefSwitch("New AI Analysis Reports", nAi) { nAi = it }
                            PrefSwitch("Instructor Announcements", nAnnounce) { nAnnounce = it }

                            Button(
                                onClick = { onSaveProfile(nameInput, phoneInput, bioInput, nExpiry, nLive, nAi, nAnnounce) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Profile Changes")
                            }
                        }
                    }
                }

                item {
                    var specialty by remember { mutableStateOf("") }
                    var instBio by remember { mutableStateOf("") }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Instructor Registration", style = MaterialTheme.typography.titleMedium)
                            Text("Status: ${profile?.instructorStatus ?: "NONE"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            if (profile?.instructorStatus == "NONE") {
                                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Art Specialty (e.g., Watercolor Portraits)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = instBio, onValueChange = { instBio = it }, label = { Text("Teaching Experience") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (specialty.isNotBlank()) onApplyInstructor(specialty, instBio)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Submit Instructor Verification Request")
                                }
                            } else {
                                Text("Your instructor verification is ${profile?.instructorStatus}. Approved instructors can publish courses and host live classes.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun PlatformInfoPageScreen(
    pageKey: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val (title, body) = when (pageKey) {
        "about" -> "About Us" to "Atelier AI is a global AI-powered Art Learning Platform uniting structured drawing and painting courses, live studio mentorship, daily creative challenges, and encouraging Gemini Vision drawing critique."
        "contact" -> "Contact Us" to "Support Email: support@atelierai.art\nInstructor Relations: studio@atelierai.art\nPlatform Administrator: artabhisheksharma2025@gmail.com\nHours: Mon–Sat, 9:00 AM – 7:00 PM IST"
        "help" -> "Help Center & FAQs" to CatalogSeedData.faqs.joinToString("\n\n") { "Q: ${it.question}\nA: ${it.answer}" }
        "privacy" -> "Privacy Policy" to "Your profile, learning progress, AI analysis history, and personal gallery are isolated per account in Cloud Firestore. Private gallery artworks are visible only to you unless you explicitly switch visibility to Public."
        else -> "Terms & Conditions" to "Individual paid courses and Masterclasses grant time-based access for their configured duration (7–365+ days). Your lesson completion progress is stored permanently and restored upon renewal. Subscriptions are managed separately from individual Masterclasses."
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
