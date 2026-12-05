package com.example.data.repository

import android.util.Log
import com.example.core.DateTimeUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CatalogSeedData
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.CourseEnrollment
import com.example.data.model.CourseLevel
import com.example.data.model.CourseReview
import com.example.data.model.CourseStatus
import com.example.data.model.Lesson
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class CourseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeApprovedCourses(): Flow<List<Course>> =
        db.collection("courses")
            .whereEqualTo("status", CourseStatus.APPROVED.name)
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val remoteIds = remote.map { it.id }.toSet()
                val merged = remote + CatalogSeedData.starterCourses.filter { it.id !in remoteIds }
                merged.sortedByDescending { it.featuredFlag }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "courses")
                throw error
            }

    fun observeInstructorCourses(instructorId: String): Flow<List<Course>> = flow {
        require(instructorId.isNotBlank())
        emitAll(
            db.collection("courses")
                .whereEqualTo("instructorId", instructorId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "courses")
                    throw error
                }
        )
    }

    fun observeAllCoursesAdmin(): Flow<List<Course>> =
        db.collection("courses")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val remoteIds = remote.map { it.id }.toSet()
                remote + CatalogSeedData.starterCourses.filter { it.id !in remoteIds }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "courses")
                throw error
            }

    fun observeLessons(courseId: String, instructorId: String): Flow<List<Lesson>> =
        db.collection("courses").document(courseId).collection("lessons")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (remote.isEmpty()) CatalogSeedData.starterLessonsFor(courseId, instructorId)
                else remote.sortedBy { it.orderIndex }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("CourseRepo", "Falling back to starter lessons for $courseId", firestoreError ?: error)
                emit(CatalogSeedData.starterLessonsFor(courseId, instructorId))
            }

    fun observeReviews(courseId: String): Flow<List<CourseReview>> =
        db.collection("courses").document(courseId).collection("reviews")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CourseReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeMyEnrollments(userId: String): Flow<List<CourseEnrollment>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/enrollments"
        emitAll(
            db.collection("users").document(userId).collection("enrollments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CourseEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun enrollOrRenewFreeCourse(
        userId: String,
        course: Course,
        existingEnrollment: CourseEnrollment?
    ): Result<Unit> {
        val path = "users/$userId/enrollments/${course.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write rejected." }
            require(course.parsedAccessType == CourseAccessType.FREE || course.priceInr == 0L) {
                "Paid courses require backend payment verification."
            }
            val nowMs = System.currentTimeMillis()
            val expiryTimestamp = Timestamp(Date(nowMs + course.durationDays * 86_400_000L))
            val docRef = db.document(path)
            if (existingEnrollment == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id,
                        "courseTitle" to course.title.take(140),
                        "accessType" to CourseAccessType.FREE.name,
                        "durationDays" to course.durationDays,
                        "purchasedAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to expiryTimestamp,
                        "completedLessonIds" to emptyList<String>(),
                        "savedLessonIds" to emptyList<String>(),
                        "lastLessonId" to "",
                        "lastPositionSeconds" to 0L,
                        "progressPercent" to 0L,
                        "certificateId" to "",
                        "reminder7dSent" to false,
                        "reminder3dSent" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                // Renewing restores all permanent progress (`completedLessonIds`, `progressPercent`, etc.)
                docRef.update(
                    mapOf(
                        "durationDays" to course.durationDays,
                        "purchasedAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to expiryTimestamp,
                        "reminder7dSent" to false,
                        "reminder3dSent" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLessonProgress(
        userId: String,
        course: Course,
        enrollment: CourseEnrollment,
        lessonId: String,
        totalLessonsCount: Int,
        markCompleted: Boolean,
        toggleSave: Boolean,
        positionSeconds: Long
    ): Result<Long> {
        val path = "users/$userId/enrollments/${course.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val completedSet = enrollment.completedLessonIds.toMutableSet()
            if (markCompleted) completedSet.add(lessonId)
            val savedSet = enrollment.savedLessonIds.toMutableSet()
            if (toggleSave) {
                if (!savedSet.add(lessonId)) savedSet.remove(lessonId)
            }
            val denom = totalLessonsCount.coerceAtLeast(1)
            val pct = ((completedSet.size.toDouble() / denom) * 100.0).toLong().coerceIn(0L, 100L)

            db.document(path).update(
                mapOf(
                    "completedLessonIds" to completedSet.toList().take(200),
                    "savedLessonIds" to savedSet.toList().take(200),
                    "lastLessonId" to lessonId,
                    "lastPositionSeconds" to positionSeconds.coerceAtLeast(0L),
                    "progressPercent" to pct,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(pct)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkAndEmitExpiryReminders(
        userId: String,
        enrollments: List<CourseEnrollment>
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != userId) return
        enrollments.forEach { enrollment ->
            val daysLeft = DateTimeUtils.remainingDays(enrollment.expiresAt)
            if (daysLeft in 1L..7L && !enrollment.reminder7dSent) {
                runCatching {
                    db.collection("users").document(uid)
                        .collection("enrollments").document(enrollment.courseId)
                        .update(mapOf("reminder7dSent" to true, "updatedAt" to FieldValue.serverTimestamp()))
                        .await()
                    db.collection("users").document(uid).collection("notifications").document().set(
                        mapOf(
                            "userId" to uid,
                            "type" to "COURSE_EXPIRY",
                            "title" to "Course Access Expiring Soon",
                            "message" to "${enrollment.courseTitle} expires in $daysLeft day(s). Your progress is saved permanently.",
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (daysLeft in 1L..3L && !enrollment.reminder3dSent) {
                runCatching {
                    db.collection("users").document(uid)
                        .collection("enrollments").document(enrollment.courseId)
                        .update(mapOf("reminder3dSent" to true, "updatedAt" to FieldValue.serverTimestamp()))
                        .await()
                    db.collection("users").document(uid).collection("notifications").document().set(
                        mapOf(
                            "userId" to uid,
                            "type" to "COURSE_EXPIRY",
                            "title" to "3-Day Expiry Reminder",
                            "message" to "Only $daysLeft day(s) left for ${enrollment.courseTitle}. Renew anytime to keep learning.",
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun submitReview(
        courseId: String,
        userName: String,
        rating: Long,
        comment: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "courses/$courseId/reviews/$uid"
        return try {
            requireUserId()
            db.document(path).set(
                mapOf(
                    "courseId" to courseId,
                    "userId" to uid,
                    "userName" to userName.trim().take(100),
                    "rating" to rating.coerceIn(1L, 5L),
                    "comment" to comment.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createCourseByInstructor(
        instructorName: String,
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
        firstLessonNotes: String,
        isAdminDirectApprove: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("courses").document()
        return try {
            requireUserId()
            val status = if (isAdminDirectApprove) CourseStatus.APPROVED.name else CourseStatus.PENDING_APPROVAL.name
            val finalPrice = if (accessType == CourseAccessType.FREE) 0L else priceInr.coerceAtLeast(99L)
            val plans = when (accessType) {
                CourseAccessType.FREE -> listOf("FREE", "BASIC", "ADVANCED", "PREMIUM")
                CourseAccessType.SUBSCRIPTION -> listOf("BASIC", "ADVANCED", "PREMIUM")
                CourseAccessType.PAID -> emptyList()
            }
            docRef.set(
                mapOf(
                    "title" to title.trim().take(140),
                    "subtitle" to subtitle.trim().take(200),
                    "description" to description.trim().take(2500),
                    "category" to category.take(60),
                    "level" to level.name,
                    "instructorId" to uid,
                    "instructorName" to instructorName.trim().take(100),
                    "accessType" to accessType.name,
                    "includedInPlans" to plans,
                    "masterclassFlag" to masterclassFlag,
                    "priceInr" to finalPrice,
                    "durationDays" to durationDays.coerceIn(1L, 3650L),
                    "totalDurationLabel" to "45m",
                    "thumbnailKey" to if (category.contains("Portrait", true)) "portrait" else "watercolor",
                    "status" to status,
                    "featuredFlag" to false,
                    "ratingAvg" to 5.0,
                    "reviewCount" to 0L,
                    "enrollmentCount" to 0L,
                    "lessonCount" to 1L,
                    "outcomes" to listOf("Step-by-step guided studio practice", "AI Art Mentor review readiness"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            docRef.collection("lessons").document("lesson_1").set(
                mapOf(
                    "courseId" to docRef.id,
                    "instructorId" to uid,
                    "title" to firstLessonTitle.trim().ifBlank { "1. Introduction & Core Technique" }.take(140),
                    "description" to description.trim().take(1500),
                    "orderIndex" to 1L,
                    "durationSeconds" to 900L,
                    "videoUrl" to "",
                    "previewFree" to true,
                    "stepNotes" to firstLessonNotes.trim().ifBlank { "Prepare your drawing surface and follow along step by step." }.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCourse(
        course: Course,
        status: CourseStatus,
        featuredFlag: Boolean,
        priceInr: Long,
        durationDays: Long,
        includedInPlans: List<String>
    ): Result<Unit> {
        val docRef = db.collection("courses").document(course.id)
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "title" to course.title,
                        "subtitle" to course.subtitle,
                        "description" to course.description,
                        "category" to course.category,
                        "level" to course.level,
                        "instructorId" to course.instructorId,
                        "instructorName" to course.instructorName,
                        "accessType" to course.accessType,
                        "includedInPlans" to includedInPlans.take(4),
                        "masterclassFlag" to course.masterclassFlag,
                        "priceInr" to priceInr.coerceAtLeast(0L),
                        "durationDays" to durationDays.coerceIn(1L, 3650L),
                        "totalDurationLabel" to course.totalDurationLabel,
                        "thumbnailKey" to course.thumbnailKey,
                        "status" to status.name,
                        "featuredFlag" to featuredFlag,
                        "ratingAvg" to course.ratingAvg,
                        "reviewCount" to course.reviewCount,
                        "enrollmentCount" to course.enrollmentCount,
                        "lessonCount" to course.lessonCount,
                        "outcomes" to course.outcomes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "status" to status.name,
                        "featuredFlag" to featuredFlag,
                        "priceInr" to priceInr.coerceAtLeast(0L),
                        "durationDays" to durationDays.coerceIn(1L, 3650L),
                        "includedInPlans" to includedInPlans.take(4),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
