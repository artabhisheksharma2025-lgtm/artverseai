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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ALL_ART_CATEGORIES
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.CourseEnrollment
import com.example.data.model.CourseLevel
import com.example.core.DateTimeUtils
import com.example.ui.components.AtelierCourseCard
import com.example.ui.components.EmptyStudioCard

@Composable
fun ExploreCoursesScreen(
    courses: List<Course>,
    enrollments: List<CourseEnrollment>,
    onCourseClick: (Course) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedAccessFilter by remember { mutableStateOf("All") }
    var selectedLevel by remember { mutableStateOf("All") }

    val filteredCourses = remember(courses, searchQuery, selectedCategory, selectedAccessFilter, selectedLevel) {
        courses.filter { course ->
            val matchesQuery = searchQuery.isBlank() ||
                course.title.contains(searchQuery, ignoreCase = true) ||
                course.instructorName.contains(searchQuery, ignoreCase = true) ||
                course.category.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || course.category == selectedCategory
            val matchesAccess = when (selectedAccessFilter) {
                "Free" -> course.parsedAccessType == CourseAccessType.FREE
                "Paid" -> course.parsedAccessType == CourseAccessType.PAID
                "Subscription" -> course.parsedAccessType == CourseAccessType.SUBSCRIPTION
                "Masterclass" -> course.masterclassFlag
                else -> true
            }
            val matchesLevel = selectedLevel == "All" || course.parsedLevel.label == selectedLevel
            matchesQuery && matchesCategory && matchesAccess && matchesLevel
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Art Course Marketplace",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search courses, instructors, mediums...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search courses") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("course_search_input")
            )
        }

        // Access Type & Level Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val accessTabs = listOf("All", "Free", "Paid", "Subscription", "Masterclass")
                items(accessTabs) { filter ->
                    FilterChip(
                        selected = selectedAccessFilter == filter,
                        onClick = { selectedAccessFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val levels = listOf("All") + CourseLevel.entries.map { it.label }
                items(levels) { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { selectedLevel = lvl },
                        label = { Text(lvl) }
                    )
                }
            }
        }

        // 15 Art Categories Filter Chips
        item {
            Text("Categories", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val cats = listOf("All") + ALL_ART_CATEGORIES
                items(cats) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filteredCourses.isEmpty()) {
            item {
                EmptyStudioCard(
                    title = "No Matching Courses",
                    message = "Try clearing your search or selecting another art category."
                )
            }
        } else {
            items(filteredCourses, key = { it.id }) { course ->
                val enrollment = enrollments.firstOrNull { it.courseId == course.id }
                AtelierCourseCard(
                    course = course,
                    onClick = { onCourseClick(course) },
                    remainingDaysBadge = enrollment?.let { DateTimeUtils.remainingDays(it.expiresAt) },
                    progressPercent = enrollment?.progressPercent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
