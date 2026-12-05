package com.example.data.repository

import android.util.Log
import com.example.core.DateTimeUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiAnalysisRecord
import com.example.data.model.AppNotification
import com.example.data.model.CatalogSeedData
import com.example.data.model.Certificate
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.GalleryArtwork
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveClass
import com.example.data.model.PaymentTransaction
import com.example.data.model.PracticeLog
import com.example.data.model.SubscriptionPlan
import com.example.data.model.WithdrawalRequest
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
import java.util.UUID

class LearningEngagementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- AI ANALYSES HISTORY ---

    fun observeAiAnalyses(userId: String): Flow<List<AiAnalysisRecord>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("ai_analyses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiAnalysisRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, "users/$userId/ai_analyses")
                    }
                    throw error
                }
        )
    }

    suspend fun saveAiAnalysis(userId: String, record: AiAnalysisRecord): Result<String> {
        val docRef = db.collection("users").document(userId).collection("ai_analyses").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to record.title.trim().take(140),
                    "promptNotes" to record.promptNotes.trim().take(600),
                    "overallScore" to record.overallScore.coerceIn(0L, 100L),
                    "accuracyPercent" to record.accuracyPercent.coerceIn(0L, 100L),
                    "categoryScores" to record.categoryScores,
                    "mistakesFound" to record.mistakesFound.take(20),
                    "goodThings" to record.goodThings.take(20),
                    "areasToImprove" to record.areasToImprove.take(20),
                    "stepByStepGuide" to record.stepByStepGuide.take(20),
                    "practiceSuggestions" to record.practiceSuggestions.take(20),
                    "recommendedLessons" to record.recommendedLessons.take(20),
                    "encouragingSummary" to record.encouragingSummary.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotification(
                userId = uid,
                type = "AI_REPORT",
                title = "New AI Analysis Report Ready",
                message = "${record.title}: Overall score ${record.overallScore}/100 (${record.accuracyPercent}% accuracy)."
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PERSONAL & PUBLIC GALLERY ---

    fun observeMyGallery(userId: String): Flow<List<GalleryArtwork>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("gallery")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GalleryArtwork::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, "users/$userId/gallery")
                    }
                    throw error
                }
        )
    }

    fun observePublicGallery(): Flow<List<GalleryArtwork>> =
        db.collection("public_gallery")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(GalleryArtwork::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }

    suspend fun saveArtwork(
        userId: String,
        artistName: String,
        title: String,
        description: String,
        category: String,
        visibility: String,
        stageLabel: String,
        imageUriString: String
    ): Result<Unit> {
        val personalRef = db.collection("users").document(userId).collection("gallery").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "artistName" to artistName.trim().take(100),
                "title" to title.trim().take(120),
                "description" to description.trim().take(600),
                "category" to category.take(60),
                "visibility" to visibility,
                "stageLabel" to stageLabel.take(40),
                "imageUriString" to imageUriString.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            personalRef.set(payload).await()
            if (visibility == "PUBLIC") {
                db.collection("public_gallery").document(personalRef.id).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, personalRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleArtworkVisibility(userId: String, artwork: GalleryArtwork): Result<Unit> {
        val nextVis = if (artwork.visibility == "PUBLIC") "PRIVATE" else "PUBLIC"
        val personalRef = db.collection("users").document(userId).collection("gallery").document(artwork.id)
        val publicRef = db.collection("public_gallery").document(artwork.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            personalRef.update(mapOf("visibility" to nextVis, "updatedAt" to FieldValue.serverTimestamp())).await()
            if (nextVis == "PUBLIC") {
                publicRef.set(
                    mapOf(
                        "userId" to uid,
                        "artistName" to artwork.artistName,
                        "title" to artwork.title,
                        "description" to artwork.description,
                        "category" to artwork.category,
                        "visibility" to "PUBLIC",
                        "stageLabel" to artwork.stageLabel,
                        "imageUriString" to artwork.imageUriString,
                        "createdAt" to (artwork.createdAt ?: FieldValue.serverTimestamp()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                publicRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, personalRef.path)
            Result.failure(e)
        }
    }

    // --- DAILY PRACTICE LOGS ---

    fun observePracticeLogs(userId: String): Flow<List<PracticeLog>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("practice_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PracticeLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, "users/$userId/practice_logs")
                    }
                    throw error
                }
        )
    }

    suspend fun addPracticeLog(
        userId: String,
        challengeId: String,
        challengeTitle: String,
        level: String,
        notes: String,
        aiFeedbackSummary: String,
        score: Long
    ): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("practice_logs").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "challengeId" to challengeId,
                    "challengeTitle" to challengeTitle.take(140),
                    "level" to level.take(40),
                    "notes" to notes.trim().take(800),
                    "aiFeedbackSummary" to aiFeedbackSummary.take(1500),
                    "score" to score.coerceIn(0L, 100L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- CERTIFICATES ---

    fun observeCertificates(userId: String): Flow<List<Certificate>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("certificates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    throw error
                }
        )
    }

    suspend fun issueCertificateIfEligible(
        userId: String,
        studentName: String,
        course: Course,
        enrollment: CourseEnrollment
    ): Result<Certificate?> {
        if (enrollment.progressPercent < 100L) return Result.success(null)
        if (enrollment.certificateId.isNotBlank()) return Result.success(null)
        val certRef = db.collection("users").document(userId).collection("certificates").document(course.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val existing = certRef.get().await()
            if (existing.exists()) {
                return Result.success(existing.toObject(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            }
            val code = "ATL-${UUID.randomUUID().toString().take(8).uppercase()}"
            val dateLabel = DateTimeUtils.formatDate(Timestamp.now())
            certRef.set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().take(100),
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "instructorName" to course.instructorName.take(100),
                    "completionDateLabel" to dateLabel,
                    "verificationCode" to code,
                    "platformName" to "Atelier AI",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid)
                .collection("enrollments").document(course.id)
                .update(mapOf("certificateId" to certRef.id, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            createNotification(
                userId = uid,
                type = "CERTIFICATE",
                title = "Certificate Unlocked!",
                message = "You completed ${course.title}. Download your verified PDF certificate anytime."
            )
            Result.success(
                Certificate(
                    id = certRef.id,
                    userId = uid,
                    studentName = studentName,
                    courseId = course.id,
                    courseTitle = course.title,
                    instructorName = course.instructorName,
                    completionDateLabel = dateLabel,
                    verificationCode = code,
                    platformName = "Atelier AI"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, certRef.path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    throw error
                }
        )
    }

    suspend fun createNotification(userId: String, type: String, title: String, message: String) {
        runCatching {
            db.collection("users").document(userId).collection("notifications").document().set(
                mapOf(
                    "userId" to userId,
                    "type" to type.take(50),
                    "title" to title.take(140),
                    "message" to message.take(500),
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- LIVE CLASSES & CHAT ---

    fun observeApprovedLiveClasses(): Flow<List<LiveClass>> =
        db.collection("live_classes")
            .whereEqualTo("approvalStatus", "APPROVED")
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(LiveClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val ids = remote.map { it.id }.toSet()
                remote + CatalogSeedData.starterLiveClasses.filter { it.id !in ids }
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(CatalogSeedData.starterLiveClasses)
            }

    fun observeAllLiveClassesAdmin(): Flow<List<LiveClass>> =
        db.collection("live_classes")
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(LiveClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val ids = remote.map { it.id }.toSet()
                remote + CatalogSeedData.starterLiveClasses.filter { it.id !in ids }
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(CatalogSeedData.starterLiveClasses)
            }

    fun observeLiveChat(classId: String): Flow<List<LiveChatMessage>> =
        db.collection("live_classes").document(classId).collection("chat")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }

    suspend fun scheduleLiveClass(
        instructorName: String,
        title: String,
        description: String,
        category: String,
        durationMinutes: Long,
        recordingEnabled: Boolean,
        isAdminDirectApprove: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("live_classes").document()
        return try {
            requireUserId()
            docRef.set(
                mapOf(
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1200),
                    "category" to category.take(60),
                    "instructorId" to uid,
                    "instructorName" to instructorName.trim().take(100),
                    "scheduledAtMillis" to (System.currentTimeMillis() + 3600_000L * 24),
                    "durationMinutes" to durationMinutes.coerceIn(15L, 240L),
                    "status" to "UPCOMING",
                    "approvalStatus" to if (isAdminDirectApprove) "APPROVED" else "PENDING",
                    "recordingEnabled" to recordingEnabled,
                    "recordingUrl" to "",
                    "attendeeUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun registerForLiveClass(liveClass: LiveClass): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("live_classes").document(liveClass.id)
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Ask an Admin to publish starter catalog to Firestore to save live registrations."))
            }
            val updated = (liveClass.attendeeUids + uid).distinct().take(500)
            docRef.update(mapOf("attendeeUids" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            createNotification(
                userId = uid,
                type = "LIVE_CLASS",
                title = "Registered for Live Class",
                message = "You are registered for ${liveClass.title}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveChatMessage(
        classId: String,
        userName: String,
        roleLabel: String,
        message: String,
        questionFlag: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("live_classes").document(classId).collection("chat").document()
        return try {
            requireUserId()
            ref.set(
                mapOf(
                    "classId" to classId,
                    "userId" to uid,
                    "userName" to userName.trim().take(100),
                    "roleLabel" to roleLabel.take(40),
                    "message" to message.trim().take(600),
                    "questionFlag" to questionFlag,
                    "moderatedHidden" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateLiveClassStatus(
        liveClass: LiveClass,
        status: String,
        approvalStatus: String
    ): Result<Unit> {
        val docRef = db.collection("live_classes").document(liveClass.id)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to status,
                    "approvalStatus" to approvalStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PAYMENTS, INVOICES, COMMISSIONS & WITHDRAWALS ---

    fun observeMyTransactions(userId: String): Flow<List<PaymentTransaction>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, "transactions")
                    }
                    throw error
                }
        )
    }

    fun observeInstructorTransactions(instructorId: String): Flow<List<PaymentTransaction>> = flow {
        require(instructorId.isNotBlank())
        emitAll(
            db.collection("transactions")
                .whereEqualTo("instructorId", instructorId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    throw error
                }
        )
    }

    fun observeAllTransactionsAdmin(): Flow<List<PaymentTransaction>> =
        db.collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                handleFirestoreError(fe ?: error, OperationType.LIST, "transactions")
                throw error
            }

    fun observeWithdrawals(userId: String, isAdmin: Boolean): Flow<List<WithdrawalRequest>> =
        (if (isAdmin) db.collection("withdrawal_requests")
        else db.collection("withdrawal_requests").whereEqualTo("instructorId", userId))
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w("EngRepo", "Withdrawals read error", fe ?: error)
                emit(emptyList())
            }

    suspend fun createPendingCourseOrder(
        course: Course,
        paymentMethod: String,
        commissionPercent: Long,
        gatewayRefNote: String
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("transactions").document()
        return try {
            requireUserId()
            val amount = course.priceInr.coerceAtLeast(0L)
            val commission = (amount * commissionPercent) / 100L
            val earning = (amount - commission).coerceAtLeast(0L)
            val invoice = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
            docRef.set(
                mapOf(
                    "userId" to user.uid,
                    "userEmail" to (user.email ?: "").take(160),
                    "itemType" to "COURSE",
                    "itemId" to course.id,
                    "itemTitle" to course.title.take(160),
                    "paymentMethod" to paymentMethod,
                    "amountInr" to amount,
                    "platformCommissionInr" to commission,
                    "instructorEarningInr" to earning,
                    "instructorId" to course.instructorId,
                    "status" to "PENDING_GATEWAY",
                    "invoiceNumber" to invoice,
                    "gatewayRef" to gatewayRefNote.ifBlank { "Awaiting Razorpay/UPI Backend Verification" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(invoice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createPendingSubscriptionOrder(
        plan: SubscriptionPlan,
        billingCycle: String,
        paymentMethod: String,
        gatewayRefNote: String
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("transactions").document()
        return try {
            requireUserId()
            val amount = if (billingCycle == "YEARLY") plan.yearlyPriceInr else plan.monthlyPriceInr
            val invoice = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
            docRef.set(
                mapOf(
                    "userId" to user.uid,
                    "userEmail" to (user.email ?: "").take(160),
                    "itemType" to "SUBSCRIPTION",
                    "itemId" to "${plan.tier}:$billingCycle",
                    "itemTitle" to "${plan.name} ($billingCycle)".take(160),
                    "paymentMethod" to paymentMethod,
                    "amountInr" to amount,
                    "platformCommissionInr" to amount,
                    "instructorEarningInr" to 0L,
                    "instructorId" to "",
                    "status" to if (amount == 0L) "VERIFIED" else "PENDING_GATEWAY",
                    "invoiceNumber" to invoice,
                    "gatewayRef" to gatewayRefNote.ifBlank { "Awaiting Payment Gateway Backend Verification" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(invoice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun requestRefund(txId: String): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("status" to "REFUND_REQUESTED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyTransactionAndActivate(
        tx: PaymentTransaction,
        courses: List<Course>
    ): Result<Unit> {
        val txRef = db.collection("transactions").document(tx.id)
        return try {
            requireUserId()
            txRef.update(
                mapOf(
                    "status" to "VERIFIED",
                    "gatewayRef" to "Verified by Admin Ledger",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (tx.itemType == "COURSE") {
                val course = courses.firstOrNull { it.id == tx.itemId }
                val durationDays = course?.durationDays ?: 30L
                val expiryTs = Timestamp(Date(System.currentTimeMillis() + durationDays * 86_400_000L))
                val enrollRef = db.collection("users").document(tx.userId)
                    .collection("enrollments").document(tx.itemId)
                val snap = enrollRef.get().await()
                if (!snap.exists()) {
                    enrollRef.set(
                        mapOf(
                            "userId" to tx.userId,
                            "courseId" to tx.itemId,
                            "courseTitle" to tx.itemTitle.take(140),
                            "accessType" to (course?.accessType ?: "PAID"),
                            "durationDays" to durationDays,
                            "purchasedAt" to FieldValue.serverTimestamp(),
                            "expiresAt" to expiryTs,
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
                    enrollRef.update(
                        mapOf(
                            "durationDays" to durationDays,
                            "purchasedAt" to FieldValue.serverTimestamp(),
                            "expiresAt" to expiryTs,
                            "reminder7dSent" to false,
                            "reminder3dSent" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                createNotification(
                    userId = tx.userId,
                    type = "PURCHASE",
                    title = "Course Activated!",
                    message = "${tx.itemTitle} is now unlocked for $durationDays days. Invoice: ${tx.invoiceNumber}."
                )
            } else {
                val parts = tx.itemId.split(":")
                val tier = parts.getOrElse(0) { "PREMIUM" }
                val cycle = parts.getOrElse(1) { "MONTHLY" }
                val days = if (cycle == "YEARLY") 365L else 30L
                val expiryTs = Timestamp(Date(System.currentTimeMillis() + days * 86_400_000L))
                db.collection("users").document(tx.userId).update(
                    mapOf(
                        "subscriptionPlan" to tier,
                        "subscriptionBillingCycle" to cycle,
                        "subscriptionExpiresAt" to expiryTs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createNotification(
                    userId = tx.userId,
                    type = "SUBSCRIPTION",
                    title = "Subscription Activated!",
                    message = "${tx.itemTitle} is active until ${DateTimeUtils.formatDate(expiryTs)}."
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessRefund(txId: String): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("status" to "REFUNDED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestInstructorWithdrawal(
        instructorName: String,
        amountInr: Long,
        destination: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("withdrawal_requests").document()
        return try {
            requireUserId()
            require(amountInr >= 100L) { "Minimum withdrawal is ₹100." }
            ref.set(
                mapOf(
                    "instructorId" to uid,
                    "instructorName" to instructorName.trim().take(100),
                    "amountInr" to amountInr,
                    "payoutDestination" to destination.trim().take(120),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateWithdrawalStatus(reqId: String, status: String): Result<Unit> {
        val path = "withdrawal_requests/$reqId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
