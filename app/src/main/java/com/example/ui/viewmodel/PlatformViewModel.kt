package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateTimeUtils
import com.example.core.extractFirestoreErrorMessage
import com.example.data.model.AiAnalysisRecord
import com.example.data.model.AppNotification
import com.example.data.model.CatalogSeedData
import com.example.data.model.Certificate
import com.example.data.model.Course
import com.example.data.model.CourseAccessType
import com.example.data.model.CourseEnrollment
import com.example.data.model.CourseLevel
import com.example.data.model.CourseReview
import com.example.data.model.CourseStatus
import com.example.data.model.DailyChallenge
import com.example.data.model.GalleryArtwork
import com.example.data.model.Lesson
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveClass
import com.example.data.model.PaymentTransaction
import com.example.data.model.PlatformConfig
import com.example.data.model.PracticeLog
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.AiArtMentorRepository
import com.example.data.repository.CourseRepository
import com.example.data.repository.LearningEngagementRepository
import com.example.data.repository.UserAndAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiMentorState {
    data object Idle : AiMentorState
    data object Analyzing : AiMentorState
    data class ResultReady(val record: AiAnalysisRecord) : AiMentorState
    data class Error(val message: String) : AiMentorState
}

sealed interface AiCoachState {
    data object Idle : AiCoachState
    data object Loading : AiCoachState
    data class Streaming(val text: String) : AiCoachState
    data class Success(val text: String) : AiCoachState
    data class Error(val message: String) : AiCoachState
}

data class ChatTurn(val sender: String, val text: String)

class PlatformViewModel(
    private val currentUserId: String,
    private val userAdminRepo: UserAndAdminRepository,
    private val courseRepo: CourseRepository,
    private val engagementRepo: LearningEngagementRepository,
    private val aiMentorRepo: AiArtMentorRepository
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun consumeToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun postMessage(msg: String) {
        _toastMessage.value = msg
    }

    // Track recently viewed course IDs in-session
    private val _recentCourseIds = MutableStateFlow<List<String>>(emptyList())
    val recentCourseIds: StateFlow<List<String>> = _recentCourseIds.asStateFlow()

    fun markCourseViewed(courseId: String) {
        val next = (listOf(courseId) + _recentCourseIds.value.filter { it != courseId }).take(6)
        _recentCourseIds.value = next
    }

    // --- USER PROFILE & PLATFORM ---
    val profileState: StateFlow<UiState<UserProfile?>> = userAdminRepo.observeMyProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(UiState.Error(extractFirestoreErrorMessage(error, "Failed to load profile")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val platformConfig: StateFlow<PlatformConfig> = userAdminRepo.observePlatformConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val subscriptionPlans: StateFlow<List<SubscriptionPlan>> = userAdminRepo.observeSubscriptionPlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogSeedData.starterPlans)

    // --- COURSES & ENROLLMENTS ---
    val coursesState: StateFlow<UiState<List<Course>>> = courseRepo.observeApprovedCourses()
        .map<List<Course>, UiState<List<Course>>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(UiState.Error(extractFirestoreErrorMessage(error, "Failed to load courses")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val enrollments: StateFlow<List<CourseEnrollment>> = courseRepo.observeMyEnrollments(currentUserId)
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val instructorCourses: StateFlow<List<Course>> = courseRepo.observeInstructorCourses(currentUserId)
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- ENGAGEMENT STREAMS ---
    val aiAnalyses: StateFlow<List<AiAnalysisRecord>> = engagementRepo.observeAiAnalyses(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myGallery: StateFlow<List<GalleryArtwork>> = engagementRepo.observeMyGallery(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicGallery: StateFlow<List<GalleryArtwork>> = engagementRepo.observePublicGallery()
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val practiceLogs: StateFlow<List<PracticeLog>> = engagementRepo.observePracticeLogs(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val certificates: StateFlow<List<Certificate>> = engagementRepo.observeCertificates(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> = engagementRepo.observeNotifications(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveClasses: StateFlow<List<LiveClass>> = engagementRepo.observeApprovedLiveClasses()
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(CatalogSeedData.starterLiveClasses) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogSeedData.starterLiveClasses)

    val myTransactions: StateFlow<List<PaymentTransaction>> = engagementRepo.observeMyTransactions(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val instructorTransactions: StateFlow<List<PaymentTransaction>> = engagementRepo.observeInstructorTransactions(currentUserId)
        .catch { e -> if (e is CancellationException && e.cause == null) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- ADMIN STREAMS (Only active when profile has Admin / Super Admin role) ---
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminUsers: StateFlow<List<UserProfile>> = profileState.flatMapLatest { state ->
        val profile = (state as? UiState.Success)?.data
        if (profile?.isAdminRole == true) {
            userAdminRepo.observeAllUsersAdmin().catch { emit(emptyList()) }
        } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllCourses: StateFlow<List<Course>> = profileState.flatMapLatest { state ->
        val profile = (state as? UiState.Success)?.data
        if (profile?.isAdminRole == true) {
            courseRepo.observeAllCoursesAdmin().catch { emit(emptyList()) }
        } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllLiveClasses: StateFlow<List<LiveClass>> = profileState.flatMapLatest { state ->
        val profile = (state as? UiState.Success)?.data
        if (profile?.isAdminRole == true) {
            engagementRepo.observeAllLiveClassesAdmin().catch { emit(emptyList()) }
        } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllTransactions: StateFlow<List<PaymentTransaction>> = profileState.flatMapLatest { state ->
        val profile = (state as? UiState.Success)?.data
        if (profile?.isAdminRole == true) {
            engagementRepo.observeAllTransactionsAdmin().catch { emit(emptyList()) }
        } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val withdrawals: StateFlow<List<WithdrawalRequest>> = profileState.flatMapLatest { state ->
        val profile = (state as? UiState.Success)?.data
        if (profile != null) {
            engagementRepo.observeWithdrawals(currentUserId, profile.isAdminRole).catch { emit(emptyList()) }
        } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- SELECTED COURSE DETAIL & LIVE CHAT ---
    private val _selectedCourseId = MutableStateFlow<String?>(null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedCourseLessons: StateFlow<List<Lesson>> = _selectedCourseId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList())
        else {
            val courses = (coursesState.value as? UiState.Success)?.data.orEmpty()
            val instId = courses.firstOrNull { it.id == id }?.instructorId ?: ""
            courseRepo.observeLessons(id, instId)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedCourseReviews: StateFlow<List<CourseReview>> = _selectedCourseId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList())
        else courseRepo.observeReviews(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectCourse(courseId: String) {
        _selectedCourseId.value = courseId
        markCourseViewed(courseId)
    }

    private val _selectedLiveClassId = MutableStateFlow<String?>(null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedLiveChat: StateFlow<List<LiveChatMessage>> = _selectedLiveClassId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList())
        else engagementRepo.observeLiveChat(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectLiveClass(classId: String) {
        _selectedLiveClassId.value = classId
    }

    // --- AI MENTOR & AI COACH ---
    private val _aiMentorState = MutableStateFlow<AiMentorState>(AiMentorState.Idle)
    val aiMentorState: StateFlow<AiMentorState> = _aiMentorState.asStateFlow()

    private val _aiCoachState = MutableStateFlow<AiCoachState>(AiCoachState.Idle)
    val aiCoachState: StateFlow<AiCoachState> = _aiCoachState.asStateFlow()

    private val _coachHistory = MutableStateFlow<List<ChatTurn>>(emptyList())
    val coachHistory: StateFlow<List<ChatTurn>> = _coachHistory.asStateFlow()

    init {
        viewModelScope.launch {
            userAdminRepo.ensureUserProfile()
        }
        viewModelScope.launch {
            enrollments.collect { list ->
                if (list.isNotEmpty()) {
                    courseRepo.checkAndEmitExpiryReminders(currentUserId, list)
                }
            }
        }
    }

    // --- ACCESS CONTROL HELPERS ---
    fun hasActiveCourseAccess(course: Course, profile: UserProfile?, enrollment: CourseEnrollment?): Boolean {
        if (course.instructorId == currentUserId || profile?.isAdminRole == true) return true
        // Time-based individual/free enrollment check
        if (enrollment != null) {
            if (!DateTimeUtils.isExpired(enrollment.expiresAt)) return true
        }
        // Subscription access ONLY applies to SUBSCRIPTION courses (never Masterclasses or separate PAID courses)
        if (course.parsedAccessType == CourseAccessType.SUBSCRIPTION && !course.masterclassFlag) {
            val tier = profile?.parsedTier ?: SubscriptionTier.FREE
            val subActive = tier != SubscriptionTier.FREE && !DateTimeUtils.isExpired(profile?.subscriptionExpiresAt)
            if (subActive && course.includedInPlans.contains(tier.name)) return true
        }
        return false
    }

    fun remainingFreeAiQuota(profile: UserProfile?, config: PlatformConfig): Int {
        if (profile == null) return 0
        val tier = profile.parsedTier
        val subActive = tier != SubscriptionTier.FREE && !DateTimeUtils.isExpired(profile.subscriptionExpiresAt)
        if (subActive && tier != SubscriptionTier.FREE) {
            // Paid subscribers get unlimited AI (or plan configured)
            val plan = subscriptionPlans.value.firstOrNull { it.tier == tier.name }
            if (plan?.unlimitedAiFlag == true || tier == SubscriptionTier.PREMIUM || tier == SubscriptionTier.ADVANCED || tier == SubscriptionTier.BASIC) {
                return Int.MAX_VALUE
            }
        }
        val limit = config.freeDailyAiLimit.toInt().coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val windowExpired = profile.dailyAiWindowStartMs <= 0L || (now - profile.dailyAiWindowStartMs) >= 24 * 60 * 60 * 1000L
        if (windowExpired) return limit
        return (limit - profile.dailyAiUsedCount.toInt()).coerceAtLeast(0)
    }

    // --- USER ACTIONS ---
    fun updateProfile(
        displayName: String,
        phone: String,
        bio: String,
        notifyExpiry: Boolean,
        notifyLive: Boolean,
        notifyAi: Boolean,
        notifyAnnounce: Boolean
    ) {
        viewModelScope.launch {
            userAdminRepo.updateProfileDetails(displayName, phone, bio, notifyExpiry, notifyLive, notifyAi, notifyAnnounce)
                .onSuccess { showToast("Profile & notification preferences saved.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update profile.") }
        }
    }

    fun submitInstructorApplication(specialty: String, bio: String) {
        viewModelScope.launch {
            userAdminRepo.submitInstructorApplication(specialty, bio)
                .onSuccess { showToast("Instructor application submitted for Admin review.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to submit application.") }
        }
    }

    fun enrollOrRenewFreeCourse(course: Course) {
        val existing = enrollments.value.firstOrNull { it.courseId == course.id }
        viewModelScope.launch {
            courseRepo.enrollOrRenewFreeCourse(currentUserId, course, existing)
                .onSuccess {
                    val msg = if (existing == null) "Enrolled for ${course.durationDays} days!" else "Course renewed! Previous progress restored."
                    showToast(msg)
                }
                .onFailure { showToast(it.localizedMessage ?: "Enrollment failed.") }
        }
    }

    fun completeOrSaveLesson(
        course: Course,
        lessonId: String,
        totalLessons: Int,
        markCompleted: Boolean,
        toggleSave: Boolean,
        positionSeconds: Long
    ) {
        val enrollment = enrollments.value.firstOrNull { it.courseId == course.id }
        val profile = (profileState.value as? UiState.Success)?.data
        if (enrollment == null) {
            showToast("Enroll in this course first to save permanent lesson progress.")
            return
        }
        viewModelScope.launch {
            courseRepo.updateLessonProgress(
                userId = currentUserId,
                course = course,
                enrollment = enrollment,
                lessonId = lessonId,
                totalLessonsCount = totalLessons,
                markCompleted = markCompleted,
                toggleSave = toggleSave,
                positionSeconds = positionSeconds
            ).onSuccess { pct ->
                if (pct >= 100L && profile != null) {
                    val updatedEnroll = enrollment.copy(progressPercent = 100L)
                    engagementRepo.issueCertificateIfEligible(currentUserId, profile.displayName, course, updatedEnroll)
                        .onSuccess { cert ->
                            if (cert != null) showToast("100% completed! Certificate unlocked.")
                        }
                } else if (markCompleted) {
                    showToast("Lesson completed ($pct% course progress).")
                } else if (toggleSave) {
                    showToast("Updated Saved Lessons.")
                }
            }.onFailure { showToast(it.localizedMessage ?: "Could not save progress.") }
        }
    }

    fun submitCourseReview(courseId: String, rating: Long, comment: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            courseRepo.submitReview(courseId, profile.displayName, rating, comment)
                .onSuccess { showToast("Thank you for reviewing!") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to submit review.") }
        }
    }

    fun runAiDrawingAnalysis(
        context: Context,
        title: String,
        referenceUri: Uri?,
        studentUri: Uri?,
        notes: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        if (profile == null) {
            _aiMentorState.value = AiMentorState.Error("Profile still loading. Please try again.")
            return
        }
        if (profile.suspendedFlag) {
            _aiMentorState.value = AiMentorState.Error("Your account is suspended. Contact Admin support.")
            return
        }
        if (referenceUri == null || studentUri == null) {
            _aiMentorState.value = AiMentorState.Error("Please select both a Reference Image and My Drawing.")
            return
        }
        val remaining = remainingFreeAiQuota(profile, platformConfig.value)
        if (remaining <= 0) {
            val hrs = DateTimeUtils.hoursUntilReset(profile.dailyAiWindowStartMs)
            _aiMentorState.value = AiMentorState.Error(
                "Free Plan daily quota reached (1 AI Analysis per 24 hours). Resets in ~${hrs}h, or upgrade for unlimited analyses."
            )
            return
        }

        val isPaidSub = profile.parsedTier != SubscriptionTier.FREE && !DateTimeUtils.isExpired(profile.subscriptionExpiresAt)
        viewModelScope.launch {
            _aiMentorState.value = AiMentorState.Analyzing
            try {
                val refBmp = aiMentorRepo.loadScaledBitmap(context, referenceUri)
                    ?: error("Unable to read Reference Image.")
                val stuBmp = aiMentorRepo.loadScaledBitmap(context, studentUri)
                    ?: error("Unable to read My Drawing image.")

                val record = aiMentorRepo.analyzeDrawings(
                    userId = currentUserId,
                    title = title,
                    referenceBitmap = refBmp,
                    studentBitmap = stuBmp,
                    studentNotes = notes,
                    detailedMode = isPaidSub
                )
                engagementRepo.saveAiAnalysis(currentUserId, record)
                userAdminRepo.recordAiAnalysisUsage(profile)
                _aiMentorState.value = AiMentorState.ResultReady(record)
            } catch (e: TimeoutCancellationException) {
                Log.e("PlatformVM", "AI Analysis timed out", e)
                _aiMentorState.value = AiMentorState.Error("AI Mentor analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PlatformVM", "AI Analysis failed", e)
                _aiMentorState.value = AiMentorState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun resetAiMentorState() {
        _aiMentorState.value = AiMentorState.Idle
    }

    fun askAiArtCoach(question: String) {
        val clean = question.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _coachHistory.value = _coachHistory.value + ChatTurn("You", clean)
            _aiCoachState.value = AiCoachState.Loading
            try {
                var finalAnswer = ""
                aiMentorRepo.streamArtCoachReply(clean).collect { partial ->
                    finalAnswer = partial
                    _aiCoachState.value = AiCoachState.Streaming(partial)
                }
                _coachHistory.value = _coachHistory.value + ChatTurn("Atelier AI", finalAnswer)
                _aiCoachState.value = AiCoachState.Success(finalAnswer)
            } catch (e: TimeoutCancellationException) {
                _aiCoachState.value = AiCoachState.Error("AI Coach timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiCoachState.value = AiCoachState.Error(e.localizedMessage ?: "AI Coach failed.")
            }
        }
    }

    fun submitDailyPractice(challenge: DailyChallenge, notes: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _aiCoachState.value = AiCoachState.Loading
            try {
                var feedback = ""
                aiMentorRepo.streamArtCoachReply(
                    question = "Give brief, warm 3-point art feedback and 1 practice tip for this daily challenge: ${challenge.title} (${challenge.level}). Student notes: ${notes.ifBlank { "Completed today's sketch." }}"
                ).collect { feedback = it }

                engagementRepo.addPracticeLog(
                    userId = currentUserId,
                    challengeId = challenge.id,
                    challengeTitle = challenge.title,
                    level = challenge.level,
                    notes = notes,
                    aiFeedbackSummary = feedback,
                    score = 88L
                )
                userAdminRepo.updatePracticeStreak(
                    currentStreak = profile.streakDays,
                    lastPracticeDate = profile.lastPracticeDate,
                    todayKey = DateTimeUtils.todayKey(),
                    existingBadges = profile.badges
                )
                _aiCoachState.value = AiCoachState.Idle
                showToast("Daily practice logged & streak updated!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiCoachState.value = AiCoachState.Idle
                // Still save practice log cleanly even if AI stream had a transient error
                engagementRepo.addPracticeLog(
                    userId = currentUserId,
                    challengeId = challenge.id,
                    challengeTitle = challenge.title,
                    level = challenge.level,
                    notes = notes,
                    aiFeedbackSummary = e.localizedMessage ?: "Practice recorded.",
                    score = 85L
                )
                userAdminRepo.updatePracticeStreak(
                    currentStreak = profile.streakDays,
                    lastPracticeDate = profile.lastPracticeDate,
                    todayKey = DateTimeUtils.todayKey(),
                    existingBadges = profile.badges
                )
                showToast("Practice logged (AI feedback unavailable: ${e.localizedMessage}).")
            }
        }
    }

    fun saveGalleryArtwork(
        title: String,
        description: String,
        category: String,
        visibility: String,
        stageLabel: String,
        imageUriString: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            engagementRepo.saveArtwork(
                userId = currentUserId,
                artistName = profile.displayName,
                title = title,
                description = description,
                category = category,
                visibility = visibility,
                stageLabel = stageLabel,
                imageUriString = imageUriString
            ).onSuccess { showToast("Artwork saved to your $visibility gallery.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save artwork.") }
        }
    }

    fun toggleArtworkVisibility(artwork: GalleryArtwork) {
        viewModelScope.launch {
            engagementRepo.toggleArtworkVisibility(currentUserId, artwork)
                .onSuccess { showToast("Gallery visibility updated.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update visibility.") }
        }
    }

    fun registerForLiveClass(liveClass: LiveClass) {
        viewModelScope.launch {
            engagementRepo.registerForLiveClass(liveClass)
                .onSuccess { showToast("Registered for ${liveClass.title}.") }
                .onFailure { showToast(it.localizedMessage ?: "Registration failed.") }
        }
    }

    fun sendLiveChat(classId: String, message: String, isQuestion: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            engagementRepo.sendLiveChatMessage(
                classId = classId,
                userName = profile.displayName,
                roleLabel = profile.parsedRole.label,
                message = message,
                questionFlag = isQuestion
            ).onFailure { showToast(it.localizedMessage ?: "Could not send message.") }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            engagementRepo.markNotificationRead(currentUserId, notificationId)
        }
    }

    // --- CHECKOUT & TRANSACTIONS ---
    fun createCourseCheckoutOrder(course: Course, paymentMethod: String, refNote: String) {
        viewModelScope.launch {
            engagementRepo.createPendingCourseOrder(
                course = course,
                paymentMethod = paymentMethod,
                commissionPercent = platformConfig.value.commissionPercent,
                gatewayRefNote = refNote
            ).onSuccess { inv ->
                showToast("Order $inv recorded (Pending backend payment verification).")
            }.onFailure { showToast(it.localizedMessage ?: "Order failed.") }
        }
    }

    fun createSubscriptionCheckoutOrder(
        plan: SubscriptionPlan,
        billingCycle: String,
        paymentMethod: String,
        refNote: String
    ) {
        viewModelScope.launch {
            engagementRepo.createPendingSubscriptionOrder(plan, billingCycle, paymentMethod, refNote)
                .onSuccess { inv ->
                    showToast("Subscription order $inv recorded (Pending backend verification).")
                }
                .onFailure { showToast(it.localizedMessage ?: "Subscription order failed.") }
        }
    }

    fun requestRefund(txId: String) {
        viewModelScope.launch {
            engagementRepo.requestRefund(txId)
                .onSuccess { showToast("Refund request submitted for Admin review.") }
                .onFailure { showToast(it.localizedMessage ?: "Refund request failed.") }
        }
    }

    // --- INSTRUCTOR ACTIONS ---
    fun createCourseAsInstructor(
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
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            courseRepo.createCourseByInstructor(
                instructorName = profile.displayName,
                title = title,
                subtitle = subtitle,
                description = description,
                category = category,
                level = level,
                accessType = accessType,
                priceInr = priceInr,
                durationDays = durationDays,
                masterclassFlag = masterclassFlag,
                firstLessonTitle = firstLessonTitle,
                firstLessonNotes = firstLessonNotes,
                isAdminDirectApprove = profile.isAdminRole
            ).onSuccess {
                val msg = if (profile.isAdminRole) "Course published!" else "Course submitted for Admin approval."
                showToast(msg)
            }.onFailure { showToast(it.localizedMessage ?: "Course creation failed.") }
        }
    }

    fun scheduleLiveClass(
        title: String,
        description: String,
        category: String,
        durationMinutes: Long,
        recordingEnabled: Boolean
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            engagementRepo.scheduleLiveClass(
                instructorName = profile.displayName,
                title = title,
                description = description,
                category = category,
                durationMinutes = durationMinutes,
                recordingEnabled = recordingEnabled,
                isAdminDirectApprove = profile.isAdminRole
            ).onSuccess {
                showToast("Live class scheduled!")
            }.onFailure { showToast(it.localizedMessage ?: "Failed to schedule live class.") }
        }
    }

    fun requestWithdrawal(amountInr: Long, destination: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            engagementRepo.requestInstructorWithdrawal(profile.displayName, amountInr, destination)
                .onSuccess { showToast("Withdrawal request submitted.") }
                .onFailure { showToast(it.localizedMessage ?: "Withdrawal request failed.") }
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminUpdateUser(user: UserProfile, role: UserRole?, suspended: Boolean?, instructorStatus: String?) {
        viewModelScope.launch {
            userAdminRepo.adminUpdateUserStatus(user, role, suspended, instructorStatus)
                .onSuccess { showToast("Updated ${user.displayName}.") }
                .onFailure { showToast(it.localizedMessage ?: "Admin update failed.") }
        }
    }

    fun adminUpdateCourse(
        course: Course,
        status: CourseStatus,
        featuredFlag: Boolean,
        priceInr: Long,
        durationDays: Long,
        includedInPlans: List<String>
    ) {
        viewModelScope.launch {
            courseRepo.adminUpdateCourse(course, status, featuredFlag, priceInr, durationDays, includedInPlans)
                .onSuccess { showToast("Course '${course.title}' updated.") }
                .onFailure { showToast(it.localizedMessage ?: "Course update failed.") }
        }
    }

    fun adminSaveConfig(config: PlatformConfig) {
        viewModelScope.launch {
            userAdminRepo.adminSavePlatformConfig(config)
                .onSuccess { showToast("Platform settings saved.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save settings.") }
        }
    }

    fun adminSavePlan(plan: SubscriptionPlan) {
        viewModelScope.launch {
            userAdminRepo.adminSaveSubscriptionPlan(plan)
                .onSuccess { showToast("Saved ${plan.name} configuration.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save plan.") }
        }
    }

    fun adminVerifyTransaction(tx: PaymentTransaction) {
        val allCourses = adminAllCourses.value.ifEmpty { (coursesState.value as? UiState.Success)?.data.orEmpty() }
        viewModelScope.launch {
            engagementRepo.adminVerifyTransactionAndActivate(tx, allCourses)
                .onSuccess { showToast("Payment ${tx.invoiceNumber} verified & unlocked!") }
                .onFailure { showToast(it.localizedMessage ?: "Verification failed.") }
        }
    }

    fun adminRefundTransaction(txId: String) {
        viewModelScope.launch {
            engagementRepo.adminProcessRefund(txId)
                .onSuccess { showToast("Transaction marked as Refunded.") }
                .onFailure { showToast(it.localizedMessage ?: "Refund failed.") }
        }
    }

    fun adminUpdateWithdrawal(reqId: String, status: String) {
        viewModelScope.launch {
            engagementRepo.adminUpdateWithdrawalStatus(reqId, status)
                .onSuccess { showToast("Withdrawal marked $status.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update withdrawal.") }
        }
    }

    fun adminUpdateLiveClass(lc: LiveClass, status: String, approvalStatus: String) {
        viewModelScope.launch {
            engagementRepo.adminUpdateLiveClassStatus(lc, status, approvalStatus)
                .onSuccess { showToast("Live class updated.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update live class.") }
        }
    }

    fun adminPublishStarterCatalog() {
        viewModelScope.launch {
            userAdminRepo.adminPublishStarterCatalog()
                .onSuccess { showToast("Starter courses, plans & live classes published to Firestore!") }
                .onFailure { showToast(it.localizedMessage ?: "Publish failed.") }
        }
    }
}
