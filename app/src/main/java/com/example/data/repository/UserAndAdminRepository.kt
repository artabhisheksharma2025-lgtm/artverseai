package com.example.data.repository

import android.util.Log
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CatalogSeedData
import com.example.data.model.PlatformConfig
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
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

class UserAndAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank())
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = currentUser.uid
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val email = currentUser.email.orEmpty()
            val isSuperAdminEmail = email.equals("artabhisheksharma2025@gmail.com", ignoreCase = true) && currentUser.isEmailVerified
            val initialRole = if (isSuperAdminEmail) UserRole.SUPER_ADMIN.name else UserRole.STUDENT.name
            val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").ifBlank { "Atelier Artist" }

            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName.take(100),
                "email" to email.take(160),
                "phone" to (currentUser.phoneNumber ?: "").take(30),
                "bio" to "Exploring drawing, shading, and painting on Atelier AI.",
                "role" to initialRole,
                "suspendedFlag" to false,
                "instructorStatus" to if (isSuperAdminEmail) "NONE" else "NONE",
                "subscriptionPlan" to "FREE",
                "subscriptionBillingCycle" to "MONTHLY",
                "dailyAiUsedCount" to 0L,
                "dailyAiWindowStartMs" to 0L,
                "streakDays" to 0L,
                "lastPracticeDate" to "",
                "badges" to listOf("Atelier Member"),
                "notifyCourseExpiry" to true,
                "notifyLiveClasses" to true,
                "notifyAiReports" to true,
                "notifyAnnouncements" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            if (isSuperAdminEmail) {
                db.collection("admins").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "email" to email,
                        "role" to UserRole.SUPER_ADMIN.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val createdSnap = docRef.get().await()
            val created = createdSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(id = uid, userId = uid, displayName = displayName, email = email, role = initialRole)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        displayName: String,
        phone: String,
        bio: String,
        notifyCourseExpiry: Boolean,
        notifyLiveClasses: Boolean,
        notifyAiReports: Boolean,
        notifyAnnouncements: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            requireUserId()
            val cleanName = displayName.trim().take(100)
            require(cleanName.isNotBlank()) { "Display name cannot be empty." }
            db.document(docPath).update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(30),
                    "bio" to bio.trim().take(500),
                    "notifyCourseExpiry" to notifyCourseExpiry,
                    "notifyLiveClasses" to notifyLiveClasses,
                    "notifyAiReports" to notifyAiReports,
                    "notifyAnnouncements" to notifyAnnouncements,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitInstructorApplication(specialty: String, bio: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            requireUserId()
            db.document(docPath).update(
                mapOf(
                    "instructorStatus" to "PENDING",
                    "instructorSpecialty" to specialty.trim().take(120),
                    "bio" to bio.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordAiAnalysisUsage(currentProfile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            requireUserId()
            val nowMs = System.currentTimeMillis()
            val windowExpired = currentProfile.dailyAiWindowStartMs <= 0L ||
                (nowMs - currentProfile.dailyAiWindowStartMs) >= 24 * 60 * 60 * 1000L
            val nextWindowStart = if (windowExpired) nowMs else currentProfile.dailyAiWindowStartMs
            val nextCount = if (windowExpired) 1L else currentProfile.dailyAiUsedCount + 1L

            db.document(docPath).update(
                mapOf(
                    "lastAiAnalysisAt" to FieldValue.serverTimestamp(),
                    "dailyAiUsedCount" to nextCount,
                    "dailyAiWindowStartMs" to nextWindowStart,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePracticeStreak(
        currentStreak: Long,
        lastPracticeDate: String,
        todayKey: String,
        existingBadges: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            requireUserId()
            val newStreak = if (lastPracticeDate == todayKey) currentStreak.coerceAtLeast(1L) else currentStreak + 1L
            val updatedBadges = existingBadges.toMutableSet().apply {
                add("Daily Sketcher")
                if (newStreak >= 3L) add("3-Day Streak")
                if (newStreak >= 7L) add("Weekly Studio Star")
            }.toList().take(30)
            db.document(docPath).update(
                mapOf(
                    "streakDays" to newStreak,
                    "lastPracticeDate" to todayKey,
                    "badges" to updatedBadges,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- PLATFORM CONFIG & SUBSCRIPTION PLANS ---

    fun observePlatformConfig(): Flow<PlatformConfig> =
        db.collection("platform_config").document("main")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                } else {
                    PlatformConfig()
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("UserAdminRepo", "PlatformConfig fallback to defaults", firestoreError ?: error)
                emit(PlatformConfig())
            }

    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlan>> =
        db.collection("subscription_plans")
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (remote.isEmpty()) CatalogSeedData.starterPlans
                else remote.sortedBy { it.monthlyPriceInr }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("UserAdminRepo", "Plans fallback to defaults", firestoreError ?: error)
                emit(CatalogSeedData.starterPlans)
            }

    // --- ADMIN ACTIONS ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users")
                throw error
            }

    suspend fun adminUpdateUserStatus(
        targetUser: UserProfile,
        newRole: UserRole? = null,
        suspendedFlag: Boolean? = null,
        instructorStatus: String? = null
    ): Result<Unit> {
        val docPath = "users/${targetUser.userId}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newRole != null) updates["role"] = newRole.name
            if (suspendedFlag != null) updates["suspendedFlag"] = suspendedFlag
            if (instructorStatus != null) updates["instructorStatus"] = instructorStatus
            db.document(docPath).update(updates).await()

            if (newRole == UserRole.ADMIN || newRole == UserRole.SUPER_ADMIN) {
                db.collection("admins").document(targetUser.userId).set(
                    mapOf(
                        "userId" to targetUser.userId,
                        "email" to targetUser.email,
                        "role" to newRole.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminSavePlatformConfig(config: PlatformConfig): Result<Unit> {
        val path = "platform_config/main"
        return try {
            requireUserId()
            db.document(path).set(
                mapOf(
                    "heroBannerTitle" to config.heroBannerTitle.trim().take(160),
                    "heroBannerSubtitle" to config.heroBannerSubtitle.trim().take(400),
                    "announcementBanner" to config.announcementBanner.trim().take(300),
                    "commissionPercent" to config.commissionPercent.coerceIn(0L, 90L),
                    "freeDailyAiLimit" to config.freeDailyAiLimit.coerceIn(0L, 100L),
                    "paymentGatewayConfigured" to config.paymentGatewayConfigured,
                    "paymentGatewayName" to config.paymentGatewayName.trim().take(80),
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

    suspend fun adminSaveSubscriptionPlan(plan: SubscriptionPlan): Result<Unit> {
        val path = "subscription_plans/${plan.tier}"
        return try {
            requireUserId()
            db.document(path).set(
                mapOf(
                    "tier" to plan.tier,
                    "name" to plan.name.trim().take(60),
                    "tagline" to plan.tagline.trim().take(140),
                    "monthlyPriceInr" to plan.monthlyPriceInr.coerceAtLeast(0L),
                    "yearlyPriceInr" to plan.yearlyPriceInr.coerceAtLeast(0L),
                    "dailyAiLimit" to plan.dailyAiLimit.coerceAtLeast(0L),
                    "unlimitedAiFlag" to plan.unlimitedAiFlag,
                    "benefits" to plan.benefits.take(20),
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

    suspend fun adminPublishStarterCatalog(): Result<Unit> {
        return try {
            requireUserId()
            CatalogSeedData.starterPlans.forEach { plan ->
                adminSaveSubscriptionPlan(plan).getOrThrow()
            }
            adminSavePlatformConfig(PlatformConfig()).getOrThrow()
            CatalogSeedData.starterCourses.forEach { course ->
                val docRef = db.collection("courses").document(course.id)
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
                        "includedInPlans" to course.includedInPlans,
                        "masterclassFlag" to course.masterclassFlag,
                        "priceInr" to course.priceInr,
                        "durationDays" to course.durationDays,
                        "totalDurationLabel" to course.totalDurationLabel,
                        "thumbnailKey" to course.thumbnailKey,
                        "status" to course.status,
                        "featuredFlag" to course.featuredFlag,
                        "ratingAvg" to course.ratingAvg,
                        "reviewCount" to course.reviewCount,
                        "enrollmentCount" to course.enrollmentCount,
                        "lessonCount" to course.lessonCount,
                        "outcomes" to course.outcomes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                CatalogSeedData.starterLessonsFor(course.id, course.instructorId).forEach { lesson ->
                    docRef.collection("lessons").document(lesson.id).set(
                        mapOf(
                            "courseId" to course.id,
                            "instructorId" to lesson.instructorId,
                            "title" to lesson.title,
                            "description" to lesson.description,
                            "orderIndex" to lesson.orderIndex,
                            "durationSeconds" to lesson.durationSeconds,
                            "videoUrl" to lesson.videoUrl,
                            "previewFree" to lesson.previewFree,
                            "stepNotes" to lesson.stepNotes,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            CatalogSeedData.starterLiveClasses.forEach { lc ->
                db.collection("live_classes").document(lc.id).set(
                    mapOf(
                        "title" to lc.title,
                        "description" to lc.description,
                        "category" to lc.category,
                        "instructorId" to lc.instructorId,
                        "instructorName" to lc.instructorName,
                        "scheduledAtMillis" to lc.scheduledAtMillis,
                        "durationMinutes" to lc.durationMinutes,
                        "status" to lc.status,
                        "approvalStatus" to lc.approvalStatus,
                        "recordingEnabled" to lc.recordingEnabled,
                        "recordingUrl" to lc.recordingUrl,
                        "attendeeUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }
}
