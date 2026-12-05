package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateTimeUtils
import com.example.data.model.CatalogSeedData
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.GalleryArtwork
import com.example.data.model.LiveClass
import com.example.data.model.PlatformConfig
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.ui.components.AtelierCourseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge

@Composable
fun HomeScreen(
    profile: UserProfile?,
    config: PlatformConfig,
    courses: List<Course>,
    liveClasses: List<LiveClass>,
    publicGallery: List<GalleryArtwork>,
    plans: List<SubscriptionPlan>,
    onStartLearning: () -> Unit,
    onExploreCourses: () -> Unit,
    onOpenAiMentor: () -> Unit,
    onCourseClick: (Course) -> Unit,
    onOpenLiveClasses: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenInfoPage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val freeCourses = courses.filter { it.parsedAccessType == CourseAccessType.FREE }
    val premiumCourses = courses.filter { it.parsedAccessType != CourseAccessType.FREE }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Announcement Banner
        if (config.announcementBanner.isNotBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = config.announcementBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Hero Section
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(275.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_atelier_1796396671621),
                    contentDescription = "Atelier AI Art Studio Hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color(0xFF1E1038).copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Welcome back, ${profile?.displayName ?: "Artist"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFFB58A)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = config.heroBannerTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = config.heroBannerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onStartLearning,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.testTag("hero_start_learning_button")
                        ) {
                            Text("Start Learning")
                        }
                        OutlinedButton(
                            onClick = onExploreCourses,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.testTag("hero_explore_courses_button")
                        ) {
                            Text("Explore Courses")
                        }
                    }
                }
            }
        }

        // AI Art Mentor Spotlight + How It Works
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenAiMentor)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("How AI Drawing Analysis Works", style = MaterialTheme.typography.titleLarge)
                        }
                        StatusBadge(
                            text = "Gemini Vision",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StepMiniTile("1", "Reference", "Upload target art", Modifier.weight(1f))
                        StepMiniTile("2", "My Drawing", "Upload your sketch", Modifier.weight(1f))
                        StepMiniTile("3", "10-Point Guide", "Get score & fixes", Modifier.weight(1f))
                    }
                    Button(
                        onClick = onOpenAiMentor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Try AI Art Mentor Now")
                    }
                }
            }
        }

        // Popular Courses
        item {
            SectionHeader(
                title = "Popular Courses",
                subtitle = "Top-rated drawing & painting ateliers",
                actionLabel = "See All",
                onActionClick = onExploreCourses,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(courses.take(6), key = { it.id }) { course ->
                    AtelierCourseCard(
                        course = course,
                        onClick = { onCourseClick(course) },
                        modifier = Modifier.width(265.dp)
                    )
                }
            }
        }

        // Free Learning Section
        if (freeCourses.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Free Learning",
                    subtitle = "Start drawing today with zero cost",
                    actionLabel = "Browse Free",
                    onActionClick = onExploreCourses,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(freeCourses, key = { "free_${it.id}" }) { course ->
                        AtelierCourseCard(
                            course = course,
                            onClick = { onCourseClick(course) },
                            modifier = Modifier.width(250.dp)
                        )
                    }
                }
            }
        }

        // Premium Learning Section
        if (premiumCourses.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Premium & Masterclasses",
                    subtitle = "Deep mentorship & separately purchasable masterclasses",
                    actionLabel = "Plans",
                    onActionClick = onOpenSubscriptions,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(premiumCourses, key = { "prem_${it.id}" }) { course ->
                        AtelierCourseCard(
                            course = course,
                            onClick = { onCourseClick(course) },
                            modifier = Modifier.width(250.dp)
                        )
                    }
                }
            }
        }

        // Upcoming Live Classes
        item {
            SectionHeader(
                title = "Live Art Classes",
                subtitle = "Interactive teacher demos & live Q&A",
                actionLabel = "Join Studio",
                onActionClick = onOpenLiveClasses,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(liveClasses.take(4), key = { it.id }) { lc ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .width(260.dp)
                            .clickable(onClick = onOpenLiveClasses)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Text("${lc.durationMinutes}m", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(lc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            Text("With ${lc.instructorName} • ${lc.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Featured Instructors
        item {
            SectionHeader(
                title = "Featured Instructors",
                subtitle = "Verified masters across portraits, watercolor & digital art",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val instructors = listOf(
                    Triple("Maya Sen", "Charcoal & Portraits", "4.9★ • 415+ students"),
                    Triple("Elena Rostova", "Watercolor & Oil", "4.9★ • 490+ students"),
                    Triple("Aarav Mehta", "Line & Pencil Shading", "4.8★ • 1,100+ students"),
                    Triple("Kenji Takahashi", "Digital Illustration", "4.9★ • 240+ students")
                )
                items(instructors) { (name, spec, stats) ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.width(205.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(8.dp))
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(spec, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(stats, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Student Public Gallery Showcase
        if (publicGallery.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Student Artwork Gallery",
                    subtitle = "Public creations shared by our community",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(publicGallery.take(6), key = { it.id }) { art ->
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.width(190.dp)
                        ) {
                            Column {
                                if (art.imageUriString.isNotBlank()) {
                                    AsyncImage(
                                        model = art.imageUriString,
                                        contentDescription = art.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(115.dp)
                                    )
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(art.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text("By ${art.artistName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Student Reviews
        item {
            SectionHeader(
                title = "Student Reviews",
                subtitle = "Real stories from learners worldwide",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatalogSeedData.starterTestimonials.forEach { t ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                repeat(t.rating) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("${t.studentName} • ${t.roleLabel}", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("\"${t.quote}\"", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Subscription Plans Preview
        item {
            SectionHeader(
                title = "Subscription Plans",
                subtitle = "Upgrade for unlimited AI Drawing Analysis",
                actionLabel = "Compare All",
                onActionClick = onOpenSubscriptions,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plans, key = { it.tier }) { plan ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (plan.tier == "PREMIUM") MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .width(215.dp)
                            .clickable(onClick = onOpenSubscriptions)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(plan.name, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = if (plan.monthlyPriceInr == 0L) "₹0 / forever" else "${DateTimeUtils.formatInr(plan.monthlyPriceInr)} / month",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(plan.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        // Footer Info Links
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Atelier AI • Global Art Learning Platform", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { onOpenInfoPage("about") }) { Text("About Us") }
                        TextButton(onClick = { onOpenInfoPage("contact") }) { Text("Contact") }
                        TextButton(onClick = { onOpenInfoPage("help") }) { Text("Help Center") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        TextButton(onClick = { onOpenInfoPage("privacy") }) { Text("Privacy Policy") }
                        TextButton(onClick = { onOpenInfoPage("terms") }) { Text("Terms & Conditions") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepMiniTile(
    stepNum: String,
    title: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "Step $stepNum",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
