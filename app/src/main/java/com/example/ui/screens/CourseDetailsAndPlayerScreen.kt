package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateTimeUtils
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.CourseEnrollment
import com.example.data.model.CourseReview
import com.example.data.model.Lesson
import com.example.data.model.UserProfile
import com.example.ui.components.StatusBadge
import com.example.ui.components.courseThumbnailRes
import kotlinx.coroutines.delay

@Composable
fun CourseDetailsScreen(
    course: Course,
    lessons: List<Lesson>,
    reviews: List<CourseReview>,
    enrollment: CourseEnrollment?,
    hasActiveAccess: Boolean,
    onBack: () -> Unit,
    onEnrollFreeOrRenew: () -> Unit,
    onStartPaidCheckout: (Course) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onSubmitReview: (Long, String) -> Unit,
    onOpenCertificates: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isExpired = enrollment != null && DateTimeUtils.isExpired(enrollment.expiresAt)
    val daysLeft = enrollment?.let { DateTimeUtils.remainingDays(it.expiresAt) } ?: 0L
    var reviewRating by remember { mutableLongStateOf(5L) }
    var reviewComment by remember { mutableStateOf("") }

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
                Text("Course Details", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = courseThumbnailRes(course.thumbnailKey)),
                        contentDescription = course.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(
                                text = course.category,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            StatusBadge(
                                text = "${course.durationDays} Days Access",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (course.masterclassFlag) {
                                StatusBadge(
                                    text = "Special Masterclass",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }

                        Text(course.title, style = MaterialTheme.typography.headlineMedium)
                        Text("Instructor: ${course.instructorName} • ${course.parsedLevel.label}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(course.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${lessons.size} Lessons • ${course.totalDurationLabel}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = DateTimeUtils.formatInr(course.priceInr),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (course.masterclassFlag) {
                            Text(
                                text = "Note: Special Masterclasses are purchased individually and are not unlocked automatically by platform subscriptions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Time-Based Access & Permanent Progress Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (isExpired) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (enrollment != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isExpired) "Course Access Expired" else "Active Access: $daysLeft days left",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${enrollment.progressPercent}% Done",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (enrollment.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        if (isExpired) {
                            Text(
                                text = "Your completed lessons (${enrollment.completedLessonIds.size}/${lessons.size}) are saved permanently. Renew this course to unlock lessons and continue from where you left off.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else if (enrollment.progressPercent >= 100L) {
                            OutlinedButton(onClick = onOpenCertificates) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("View & Download Certificate PDF")
                            }
                        }
                    }

                    // Primary Action Button
                    when {
                        isExpired -> {
                            Button(
                                onClick = {
                                    if (course.parsedAccessType == CourseAccessType.FREE || course.priceInr == 0L) {
                                        onEnrollFreeOrRenew()
                                    } else {
                                        onStartPaidCheckout(course)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("renew_course_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Renew Course (${course.durationDays} Days)")
                            }
                        }
                        hasActiveAccess -> {
                            val resumeLesson = lessons.firstOrNull { it.id == enrollment?.lastLessonId } ?: lessons.firstOrNull()
                            Button(
                                onClick = { if (resumeLesson != null) onOpenLesson(resumeLesson) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("resume_course_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (enrollment?.lastLessonId?.isNotBlank() == true) "Resume Watching" else "Start First Lesson")
                            }
                            if (enrollment == null && course.parsedAccessType == CourseAccessType.FREE) {
                                OutlinedButton(onClick = onEnrollFreeOrRenew, modifier = Modifier.fillMaxWidth()) {
                                    Text("Track Progress & Earn Certificate (Free)")
                                }
                            }
                        }
                        course.parsedAccessType == CourseAccessType.FREE || course.priceInr == 0L -> {
                            Button(
                                onClick = onEnrollFreeOrRenew,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("enroll_free_course_button")
                            ) {
                                Text("Enroll Free (${course.durationDays} Days Access)")
                            }
                        }
                        else -> {
                            Button(
                                onClick = { onStartPaidCheckout(course) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("purchase_course_button")
                            ) {
                                Text("Purchase Course • ${DateTimeUtils.formatInr(course.priceInr)} (${course.durationDays}d)")
                            }
                        }
                    }
                }
            }
        }

        // Outcomes
        if (course.outcomes.isNotEmpty()) {
            item {
                Text("What You Will Learn", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                course.outcomes.forEach { outcome ->
                    Row(modifier = Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(outcome, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Lessons List
        item {
            Text("Course Curriculum", style = MaterialTheme.typography.titleLarge)
        }
        items(lessons, key = { it.id }) { lesson ->
            val unlocked = hasActiveAccess || lesson.previewFree
            val completed = enrollment?.completedLessonIds?.contains(lesson.id) == true
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = unlocked) { onOpenLesson(lesson) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            completed -> Icons.Filled.CheckCircle
                            unlocked -> Icons.Filled.PlayArrow
                            else -> Icons.Filled.Lock
                        },
                        contentDescription = null,
                        tint = when {
                            completed -> MaterialTheme.colorScheme.tertiary
                            unlocked -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${DateTimeUtils.formatDurationSeconds(lesson.durationSeconds)} • ${if (lesson.previewFree) "Free Preview" else if (unlocked) "Unlocked" else "Locked"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Student Reviews
        item {
            Text("Student Reviews", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Leave a Review", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1L..5L).forEach { star ->
                            FilterChip(
                                selected = reviewRating == star,
                                onClick = { reviewRating = star },
                                label = { Text("${star}★") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        placeholder = { Text("Share your learning experience...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (reviewComment.isNotBlank()) {
                                onSubmitReview(reviewRating, reviewComment)
                                reviewComment = ""
                            }
                        }
                    ) {
                        Text("Post Review")
                    }
                }
            }
        }

        items(reviews, key = { it.id }) { rev ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rev.userName, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                        Text("${rev.rating}", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun VideoPlayerScreen(
    course: Course,
    lessons: List<Lesson>,
    initialLesson: Lesson,
    enrollment: CourseEnrollment?,
    onBack: () -> Unit,
    onUpdateProgress: (lessonId: String, markCompleted: Boolean, toggleSave: Boolean, positionSeconds: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var currentLesson by remember(initialLesson.id) { mutableStateOf(initialLesson) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var selectedQuality by remember { mutableStateOf("1080p HD") }
    var fullscreenMode by remember { mutableStateOf(false) }
    var positionSeconds by remember(currentLesson.id) {
        mutableLongStateOf(
            if (enrollment?.lastLessonId == currentLesson.id) enrollment.lastPositionSeconds else 0L
        )
    }

    LaunchedEffect(isPlaying, playbackSpeed, currentLesson.id) {
        while (isPlaying && positionSeconds < currentLesson.durationSeconds) {
            delay((1000L / playbackSpeed).toLong().coerceAtLeast(250L))
            positionSeconds += 1L
        }
        if (positionSeconds >= currentLesson.durationSeconds) {
            isPlaying = false
        }
    }

    val currentIndex = lessons.indexOfFirst { it.id == currentLesson.id }.coerceAtLeast(0)
    val isCompleted = enrollment?.completedLessonIds?.contains(currentLesson.id) == true
    val isSaved = enrollment?.savedLessonIds?.contains(currentLesson.id) == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!fullscreenMode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    onUpdateProgress(currentLesson.id, false, false, positionSeconds)
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Course")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(course.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(currentLesson.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }

        // Protected Studio Video Viewport (no direct download affordance)
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A122B)),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (fullscreenMode) 340.dp else 220.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = courseThumbnailRes(course.thumbnailKey)),
                    contentDescription = currentLesson.title,
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Protected Stream • $selectedQuality • ${playbackSpeed}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondary)
                            .testTag("video_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { fullscreenMode = !fullscreenMode },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = if (fullscreenMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = "Toggle Fullscreen",
                        tint = Color.White
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        DateTimeUtils.formatDurationSeconds(positionSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                    Slider(
                        value = positionSeconds.toFloat(),
                        onValueChange = { positionSeconds = it.toLong() },
                        valueRange = 0f..currentLesson.durationSeconds.toFloat().coerceAtLeast(1f),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    Text(
                        DateTimeUtils.formatDurationSeconds(currentLesson.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        // Speed, Quality & Lesson Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                FilterChip(
                    selected = playbackSpeed == spd,
                    onClick = { playbackSpeed = spd },
                    label = { Text("${spd}x") }
                )
            }
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = selectedQuality == "1080p HD",
                onClick = { selectedQuality = if (selectedQuality == "1080p HD") "720p" else "1080p HD" },
                label = { Text(selectedQuality) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (currentIndex > 0) {
                        onUpdateProgress(currentLesson.id, false, false, positionSeconds)
                        currentLesson = lessons[currentIndex - 1]
                        isPlaying = false
                    }
                },
                enabled = currentIndex > 0,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null)
                Text("Prev")
            }
            Button(
                onClick = {
                    onUpdateProgress(currentLesson.id, true, false, positionSeconds)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("mark_lesson_completed_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isCompleted) "Completed" else "Complete")
            }
            OutlinedButton(
                onClick = {
                    if (currentIndex < lessons.lastIndex) {
                        onUpdateProgress(currentLesson.id, false, false, positionSeconds)
                        currentLesson = lessons[currentIndex + 1]
                        isPlaying = false
                    }
                },
                enabled = currentIndex < lessons.lastIndex,
                modifier = Modifier.weight(1f)
            ) {
                Text("Next")
                Icon(Icons.Filled.SkipNext, contentDescription = null)
            }
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Studio Step Notes", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onUpdateProgress(currentLesson.id, false, true, positionSeconds) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Save Lesson",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Text(currentLesson.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(currentLesson.stepNotes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
