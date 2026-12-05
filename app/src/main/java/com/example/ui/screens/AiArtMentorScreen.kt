package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateTimeUtils
import com.example.data.model.AiAnalysisRecord
import com.example.data.model.PlatformConfig
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AiCoachState
import com.example.ui.viewmodel.AiMentorState
import com.example.ui.viewmodel.ChatTurn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiArtMentorScreen(
    profile: UserProfile?,
    config: PlatformConfig,
    remainingFreeQuota: Int,
    mentorState: AiMentorState,
    coachState: AiCoachState,
    coachHistory: List<ChatTurn>,
    analysisHistory: List<AiAnalysisRecord>,
    onAnalyzeDrawings: (String, Uri?, Uri?, String) -> Unit,
    onResetAnalysis: () -> Unit,
    onAskCoach: (String) -> Unit,
    onOpenSubscriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Compare", "AI Coach", "History")

    var titleText by remember { mutableStateOf("Portrait & Shading Study") }
    var notesText by remember { mutableStateOf("") }
    var referenceUri by remember { mutableStateOf<Uri?>(null) }
    var studentUri by remember { mutableStateOf<Uri?>(null) }
    var coachQuestion by remember { mutableStateOf("") }

    var beforeRecordId by remember { mutableStateOf<String?>(null) }
    var afterRecordId by remember { mutableStateOf<String?>(null) }

    val refPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) referenceUri = uri
    }
    val studentPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) studentUri = uri
    }

    val isUnlimited = remainingFreeQuota == Int.MAX_VALUE

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_mentor_hero_1796396671698),
                        contentDescription = "AI Art Mentor comparison preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI Art Mentor",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusBadge(
                                text = if (isUnlimited) "Unlimited (${profile?.parsedTier?.label ?: "Paid"})"
                                else "$remainingFreeQuota / ${config.freeDailyAiLimit} Free Today",
                                containerColor = if (isUnlimited) MaterialTheme.colorScheme.primaryContainer
                                else if (remainingFreeQuota > 0) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (isUnlimited) MaterialTheme.colorScheme.onPrimaryContainer
                                else if (remainingFreeQuota > 0) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Upload your Reference Image and My Drawing for gentle, honest feedback across 10 drawing dimensions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isUnlimited && remainingFreeQuota == 0) {
                            Spacer(Modifier.height(10.dp))
                            val resetHrs = DateTimeUtils.hoursUntilReset(profile?.dailyAiWindowStartMs ?: 0L)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Free quota resets in ~${resetHrs}h",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                OutlinedButton(onClick = onOpenSubscriptions) {
                                    Text("Unlock Unlimited")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SecondaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ImageSlotCard(
                            label = "1. Reference Image",
                            hint = "Original art/photo",
                            uri = referenceUri,
                            testTag = "pick_reference_image",
                            onClick = {
                                refPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ImageSlotCard(
                            label = "2. My Drawing",
                            hint = "Your sketch/painting",
                            uri = studentUri,
                            testTag = "pick_student_drawing",
                            onClick = {
                                studentPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Study Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("What did you focus on or struggle with? (Optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onAnalyzeDrawings(titleText, referenceUri, studentUri, notesText) },
                        enabled = mentorState !is AiMentorState.Analyzing,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("analyze_drawings_button")
                    ) {
                        if (mentorState is AiMentorState.Analyzing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Analyzing Strokes & Proportions...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Compare & Generate AI Report")
                        }
                    }
                }

                when (mentorState) {
                    is AiMentorState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = mentorState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = onResetAnalysis) { Text("Dismiss") }
                                }
                            }
                        }
                    }
                    is AiMentorState.ResultReady -> {
                        item {
                            AnalysisReportCard(record = mentorState.record)
                        }
                    }
                    else -> Unit
                }
            }

            1 -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Ask Your AI Art Coach",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Ask about Loomis facial proportions, watercolor mixing, perspective vanishing points, or pencil shading.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = coachQuestion,
                                    onValueChange = { coachQuestion = it },
                                    placeholder = { Text("e.g. How do I avoid muddy watercolor shadows?") },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (coachQuestion.isNotBlank()) {
                                            onAskCoach(coachQuestion)
                                            coachQuestion = ""
                                        }
                                    },
                                    enabled = coachState !is AiCoachState.Loading && coachState !is AiCoachState.Streaming,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .testTag("ask_ai_coach_button")
                                ) {
                                    Icon(Icons.Filled.Send, contentDescription = "Send question", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                items(coachHistory) { turn ->
                    val isUser = turn.sender == "You"
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = turn.sender,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(turn.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (coachState is AiCoachState.Streaming) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Atelier AI (typing...)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.height(4.dp))
                                Text(coachState.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else if (coachState is AiCoachState.Loading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Atelier AI is preparing your art tip...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (coachState is AiCoachState.Error) {
                    item {
                        Text(coachState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            2 -> {
                if (analysisHistory.isEmpty()) {
                    item {
                        EmptyStudioCard(
                            title = "No Drawing Analyses Yet",
                            message = "Upload a reference and your drawing in the Compare tab to build your progress timeline."
                        )
                    }
                } else {
                    if (analysisHistory.size >= 2) {
                        val before = analysisHistory.firstOrNull { it.id == beforeRecordId } ?: analysisHistory.last()
                        val after = analysisHistory.firstOrNull { it.id == afterRecordId } ?: analysisHistory.first()
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Before & After Progress Comparison", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Earlier: ${before.title}", style = MaterialTheme.typography.labelMedium)
                                            Text("${before.overallScore}/100", style = MaterialTheme.typography.headlineMedium)
                                            Text("${before.accuracyPercent}% accuracy", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Latest: ${after.title}", style = MaterialTheme.typography.labelMedium)
                                            Text("${after.overallScore}/100", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                            val delta = after.overallScore - before.overallScore
                                            val deltaTxt = if (delta >= 0) "+$delta pts improvement" else "$delta pts"
                                            Text(deltaTxt, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(analysisHistory, key = { it.id }) { item ->
                        AnalysisReportCard(record = item, compact = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageSlotCard(
    label: String,
    hint: String,
    uri: Uri?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AnalysisReportCard(
    record: AiAnalysisRecord,
    compact: Boolean = false
) {
    var expanded by remember { mutableStateOf(!compact) }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (compact) expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.title, style = MaterialTheme.typography.titleLarge)
                    Text(DateTimeUtils.formatDate(record.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(
                        text = "Score ${record.overallScore}/100",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    StatusBadge(
                        text = "${record.accuracyPercent}% Acc",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = record.encouragingSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (expanded) {
                if (record.categoryScores.isNotEmpty()) {
                    Text("10-Dimension Breakdown", style = MaterialTheme.typography.titleSmall)
                    record.categoryScores.forEach { (category, score) ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(category, style = MaterialTheme.typography.bodySmall)
                                Text("$score%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (score / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                ReportBulletSection("Good Things in Your Drawing", record.goodThings, Icons.Filled.CheckCircle, MaterialTheme.colorScheme.tertiary)
                ReportBulletSection("Mistakes Found (Gentle Notes)", record.mistakesFound, Icons.Filled.Lightbulb, MaterialTheme.colorScheme.secondary)
                ReportBulletSection("Areas to Improve", record.areasToImprove, Icons.Filled.TipsAndUpdates, MaterialTheme.colorScheme.primary)
                ReportBulletSection("Step-by-Step Correction Guide", record.stepByStepGuide, Icons.Filled.AutoAwesome, MaterialTheme.colorScheme.primary, numbered = true)
                ReportBulletSection("Practice Suggestions", record.practiceSuggestions, Icons.Filled.TipsAndUpdates, MaterialTheme.colorScheme.tertiary)
                ReportBulletSection("Recommended Lessons", record.recommendedLessons, Icons.Filled.Lightbulb, MaterialTheme.colorScheme.secondary)
            } else {
                Text("Tap to view full 10-category report", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ReportBulletSection(
    title: String,
    items: List<String>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    numbered: Boolean = false
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        items.forEachIndexed { idx, line ->
            val prefix = if (numbered) "${idx + 1}. " else "• "
            Text(
                text = "$prefix$line",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
