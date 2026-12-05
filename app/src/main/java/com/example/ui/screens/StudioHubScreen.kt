package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateTimeUtils
import com.example.data.model.ALL_ART_CATEGORIES
import com.example.data.model.CatalogSeedData
import com.example.data.model.DailyChallenge
import com.example.data.model.GalleryArtwork
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveClass
import com.example.data.model.PracticeLog
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioHubScreen(
    profile: UserProfile?,
    liveClasses: List<LiveClass>,
    liveChat: List<LiveChatMessage>,
    practiceLogs: List<PracticeLog>,
    myGallery: List<GalleryArtwork>,
    publicGallery: List<GalleryArtwork>,
    onSelectLiveClass: (String) -> Unit,
    onRegisterLiveClass: (LiveClass) -> Unit,
    onSendLiveChat: (String, String, Boolean) -> Unit,
    onSubmitPractice: (DailyChallenge, String) -> Unit,
    onSaveArtwork: (String, String, String, String, String, String) -> Unit,
    onToggleArtworkVisibility: (GalleryArtwork) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Live Classes", "Practice Zone", "My Gallery")

    var activeLiveRoom by remember { mutableStateOf<LiveClass?>(null) }
    var chatInput by remember { mutableStateOf("") }
    var isQuestionMode by remember { mutableStateOf(false) }

    var selectedChallengeLevel by remember { mutableStateOf("All") }
    var practiceNotes by remember { mutableStateOf("") }

    var artTitle by remember { mutableStateOf("") }
    var artDesc by remember { mutableStateOf("") }
    var artCategory by remember { mutableStateOf(ALL_ART_CATEGORIES.first()) }
    var artIsPublic by remember { mutableStateOf(false) }
    var artStage by remember { mutableStateOf("After Practice") }
    var pickedArtUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedArtUri = uri
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Atelier Studio Hub", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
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
            // 1. LIVE CLASSES
            0 -> {
                if (activeLiveRoom != null) {
                    val room = activeLiveRoom!!
                    item {
                        Card(
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1633)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(
                                        text = if (room.status == "LIVE") "LIVE STUDIO" else room.status,
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = Color.White
                                    )
                                    OutlinedButton(onClick = { activeLiveRoom = null }) {
                                        Text("Leave Room", color = Color.White)
                                    }
                                }
                                Text(room.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text("Instructor: ${room.instructorName} • Recording: ${if (room.recordingEnabled) "Enabled" else "Disabled"}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Filled.LiveTv, contentDescription = null, tint = Color(0xFFFFA575), modifier = Modifier.size(34.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (room.status == "COMPLETED") "Recorded Session Playback Ready"
                                            else "Interactive Live Canvas & Q&A Stage",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Live Chat & Q&A", style = MaterialTheme.typography.titleSmall)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Mark as Question", style = MaterialTheme.typography.labelSmall)
                                        Spacer(Modifier.width(6.dp))
                                        Switch(checked = isQuestionMode, onCheckedChange = { isQuestionMode = it })
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = chatInput,
                                        onValueChange = { chatInput = it },
                                        placeholder = { Text("Ask teacher or join discussion...") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    IconButton(
                                        onClick = {
                                            if (chatInput.isNotBlank()) {
                                                onSendLiveChat(room.id, chatInput, isQuestionMode)
                                                chatInput = ""
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Send, contentDescription = "Send chat", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    items(liveChat.filter { !it.moderatedHidden }, key = { it.id }) { msg ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${msg.userName} (${msg.roleLabel})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    if (msg.questionFlag) {
                                        StatusBadge("Q&A", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                }
                                Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else {
                    items(liveClasses, key = { it.id }) { lc ->
                        val isRegistered = lc.attendeeUids.contains(profile?.userId)
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatusBadge(
                                        text = lc.status,
                                        containerColor = if (lc.status == "LIVE") MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = if (lc.status == "LIVE") Color.White
                                        else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text("${lc.durationMinutes} min • ${lc.attendeeUids.size} attending", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(lc.title, style = MaterialTheme.typography.titleMedium)
                                Text(lc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("With ${lc.instructorName} • ${DateTimeUtils.formatDateMillis(lc.scheduledAtMillis)}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!isRegistered && lc.status == "UPCOMING") {
                                        OutlinedButton(onClick = { onRegisterLiveClass(lc) }) {
                                            Text("Register")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onSelectLiveClass(lc.id)
                                            activeLiveRoom = lc
                                        },
                                        modifier = Modifier.testTag("join_live_${lc.id}")
                                    ) {
                                        Text(if (lc.status == "COMPLETED") "Watch Recording" else "Enter Live Studio")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. DAILY PRACTICE ZONE
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricPillCard(
                            label = "Learning Streak",
                            value = "${profile?.streakDays ?: 0} Days",
                            icon = Icons.Filled.LocalFireDepartment,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPillCard(
                            label = "Badges Earned",
                            value = "${profile?.badges?.size ?: 1}",
                            icon = Icons.Filled.EmojiEvents,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!profile?.badges.isNullOrEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(profile!!.badges) { badge ->
                                StatusBadge(
                                    text = badge,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("All", "Beginner", "Intermediate", "Advanced")) { lvl ->
                            FilterChip(
                                selected = selectedChallengeLevel == lvl,
                                onClick = { selectedChallengeLevel = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = practiceNotes,
                        onValueChange = { practiceNotes = it },
                        label = { Text("Practice notes / what you sketched today") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val filteredChallenges = CatalogSeedData.dailyChallenges.filter {
                    selectedChallengeLevel == "All" || it.level == selectedChallengeLevel
                }
                items(filteredChallenges, key = { it.id }) { ch ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatusBadge(ch.level, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("${ch.durationMinutes} min", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(ch.title, style = MaterialTheme.typography.titleMedium)
                            Text(ch.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = {
                                    onSubmitPractice(ch, practiceNotes)
                                    practiceNotes = ""
                                },
                                modifier = Modifier.testTag("log_practice_${ch.id}")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Log Practice & Get AI Tip")
                            }
                        }
                    }
                }

                if (practiceLogs.isNotEmpty()) {
                    item {
                        Text("Practice History", style = MaterialTheme.typography.titleLarge)
                    }
                    items(practiceLogs, key = { it.id }) { log ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${log.challengeTitle} (${log.level})", style = MaterialTheme.typography.titleSmall)
                                Text(log.aiFeedbackSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 3. MY ART GALLERY
            2 -> {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Add Artwork to Personal Gallery", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable {
                                        galleryPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Pick artwork", tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (pickedArtUri != null) "Artwork Selected" else "Select Artwork Photo (Zero-Permission Picker)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            OutlinedTextField(
                                value = artTitle,
                                onValueChange = { artTitle = it },
                                label = { Text("Artwork Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = artDesc,
                                onValueChange = { artDesc = it },
                                label = { Text("Description & Medium Notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Old Sketch (Before)", "Current Study", "After AI Critique")) { st ->
                                    FilterChip(selected = artStage == st, onClick = { artStage = st }, label = { Text(st) })
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ALL_ART_CATEGORIES.take(8)) { cat ->
                                    FilterChip(selected = artCategory == cat, onClick = { artCategory = cat }, label = { Text(cat) })
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Share to Public Community Gallery", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = artIsPublic, onCheckedChange = { artIsPublic = it })
                            }
                            Button(
                                onClick = {
                                    if (artTitle.isNotBlank()) {
                                        onSaveArtwork(
                                            artTitle,
                                            artDesc,
                                            artCategory,
                                            if (artIsPublic) "PUBLIC" else "PRIVATE",
                                            artStage,
                                            pickedArtUri?.toString().orEmpty()
                                        )
                                        artTitle = ""
                                        artDesc = ""
                                        pickedArtUri = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Artwork")
                            }
                        }
                    }
                }

                if (myGallery.size >= 2) {
                    item {
                        val oldArt = myGallery.last()
                        val newArt = myGallery.first()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Old vs New Drawing Comparison", style = MaterialTheme.typography.titleMedium)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Earlier: ${oldArt.title}", style = MaterialTheme.typography.labelMedium)
                                        Text(oldArt.stageLabel, style = MaterialTheme.typography.labelSmall)
                                        if (oldArt.imageUriString.isNotBlank()) {
                                            AsyncImage(
                                                model = oldArt.imageUriString,
                                                contentDescription = oldArt.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(95.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Latest: ${newArt.title}", style = MaterialTheme.typography.labelMedium)
                                        Text(newArt.stageLabel, style = MaterialTheme.typography.labelSmall)
                                        if (newArt.imageUriString.isNotBlank()) {
                                            AsyncImage(
                                                model = newArt.imageUriString,
                                                contentDescription = newArt.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(95.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (myGallery.isEmpty()) {
                    item {
                        EmptyStudioCard(
                            title = "Your Personal Art Gallery is Empty",
                            message = "Upload your sketches and paintings privately or share them publicly whenever you choose."
                        )
                    }
                } else {
                    items(myGallery, key = { it.id }) { art ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (art.imageUriString.isNotBlank()) {
                                    AsyncImage(
                                        model = art.imageUriString,
                                        contentDescription = art.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(art.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${art.category} • ${art.stageLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = { onToggleArtworkVisibility(art) }) {
                                        Icon(
                                            imageVector = if (art.visibility == "PUBLIC") Icons.Filled.Public else Icons.Filled.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(art.visibility)
                                    }
                                }
                                if (art.description.isNotBlank()) {
                                    Text(art.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                if (publicGallery.isNotEmpty()) {
                    item {
                        Text("Community Public Showcase", style = MaterialTheme.typography.titleLarge)
                    }
                    items(publicGallery.take(10), key = { "pub_${it.id}" }) { pub ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${pub.title} — by ${pub.artistName}", style = MaterialTheme.typography.titleSmall)
                                Text("${pub.category} • ${pub.description}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
